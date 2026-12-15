package pl.empik.catalog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.product.*;
import pl.empik.catalog.entity.*;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.mapper.ProductMapper;
import pl.empik.catalog.repository.AttributeDefinitionRepository;
import pl.empik.catalog.repository.CategoryRepository;
import pl.empik.catalog.repository.ProductAttributeRepository;
import pl.empik.catalog.repository.ProductRepository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductCommandService {

    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final ProductAttributeRepository productAttributeRepository;
    private final ProductAttributeSynchronizer attributeSynchronizer;
    private final ProductMapper productMapper;
    private final ProductRepository productRepository;

    @Transactional
    public ProductDetailsDto createProduct(CreateProductRequest request) {
        String normalizedEan = request.ean().trim();
        if (productRepository.existsByEan(normalizedEan)) {
            throw CatalogException.of(ErrorCode.DUPLICATE_EAN, normalizedEan);
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, request.categoryId()));

        List<CategoryAttributeDto> effectiveDefs = categoryService.getEffectiveAttributes(category.getId());

        Product product = productMapper.toNewEntity(request, category, normalizedEan);
        product = productRepository.save(product);

        Map<Long, List<ProductAttribute>> attrsByAttrId = applyAttributesAndCompleteness(
                product, effectiveDefs, product.getStatus(), request.attributes()
        );
        productRepository.flush();

        return buildDetailsDto(product, category, effectiveDefs, attrsByAttrId);
    }

    @Transactional
    public ProductDetailsDto updateProduct(Long productId, UpdateProductRequest request) {
        Product product = productRepository.findByIdWithCategory(productId)
                .orElseThrow(() -> CatalogException.of(ErrorCode.PRODUCT_NOT_FOUND, productId));

        if (!Objects.equals(product.getVersion(), request.version())) {
            throw CatalogException.of(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }

        String normalizedEan = request.ean().trim();
        if (productRepository.existsByEanAndIdNot(normalizedEan, productId)) {
            throw CatalogException.of(ErrorCode.DUPLICATE_EAN, normalizedEan);
        }

        Category category = Objects.equals(product.getCategory().getId(), request.categoryId())
                ? product.getCategory()
                : categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, request.categoryId()));

        String fullCategoryPath = categoryService.buildFullCategoryPathName(category);
        List<CategoryAttributeDto> effectiveDefs = categoryService.getEffectiveAttributes(category.getId());

        productAttributeRepository.deleteAllByProductId(productId);
        productAttributeRepository.flush();

        Map<Long, List<ProductAttribute>> attrsByAttrId = applyAttributesAndCompleteness(
                product, effectiveDefs, request.status(), request.attributes()
        );
        productMapper.updateEntityFromRequest(product, request, category, normalizedEan);

        List<ProductAttributeValueDto> attributeDtos = effectiveDefs.stream()
                .map(def -> productMapper.toAttributeValueDto(def, attrsByAttrId.get(def.attributeId())))
                .toList();

        return new ProductDetailsDto(
                product.getId(),
                product.getVersion() + 1,
                product.getEan(),
                product.getName(),
                category.getId(),
                fullCategoryPath,
                product.getStatus(),
                product.getRequiredAttributesFilled(),
                product.getRequiredAttributesTotal(),
                product.getUpdatedAt(),
                attributeDtos
        );
    }

    private ProductDetailsDto buildDetailsDto(
            Product product,
            Category category,
            List<CategoryAttributeDto> effectiveDefs,
            Map<Long, List<ProductAttribute>> attrsByAttrId
    ) {
        List<ProductAttributeValueDto> attributeDtos = effectiveDefs.stream()
                .map(def -> productMapper.toAttributeValueDto(def, attrsByAttrId.get(def.attributeId())))
                .toList();

        return productMapper.toDetailsDto(
                product,
                categoryService.buildFullCategoryPathName(category),
                attributeDtos
        );
    }

    private Map<Long, List<ProductAttribute>> applyAttributesAndCompleteness(
            Product product,
            List<CategoryAttributeDto> effectiveDefs,
            ProductStatus targetStatus,
            List<ProductAttributeInput> inputs
    ) {
        Map<Long, CategoryAttributeDto> defByAttrId = effectiveDefs.stream()
                .collect(Collectors.toMap(CategoryAttributeDto::attributeId, Function.identity()));

        Map<Long, ProductAttributeInput> inputByAttrId = indexAndValidateInputs(inputs, defByAttrId);
        Map<Long, AttributeDefinition> attrEntitiesById = attributeDefinitionRepository
                .findAllById(inputByAttrId.keySet())
                .stream()
                .collect(Collectors.toMap(AttributeDefinition::getId, Function.identity()));

        Map<Long, List<ProductAttribute>> attrsByAttrId = new LinkedHashMap<>();
        List<ProductAttribute> toPersist = new ArrayList<>();

        for (ProductAttributeInput input : inputByAttrId.values()) {
            AttributeDefinition attrEntity = attrEntitiesById.get(input.attributeId());
            List<DictionaryValue> dictValues = List.of();

            if (attrEntity.getDataType() == AttributeDataType.DICTIONARY) {
                dictValues = attributeSynchronizer.resolveAndValidateDictionary(attrEntity, input.dictionaryValueIds());
            } else if (input.rawValue() != null && !input.rawValue().isBlank()) {
                attrEntity.getDataType().validateScalar(input.rawValue().trim(), attrEntity.getCode());
            }

            List<ProductAttribute> built = attributeSynchronizer.buildEntities(product, attrEntity, input, dictValues);
            if (!built.isEmpty()) {
                attrsByAttrId.put(attrEntity.getId(), built);
                toPersist.addAll(built);
            }
        }

        if (!toPersist.isEmpty()) {
            productAttributeRepository.saveAll(toPersist);
        }

        int requiredTotal = (int) effectiveDefs.stream().filter(CategoryAttributeDto::required).count();
        int requiredFilled = attributeSynchronizer.countRequiredFilled(effectiveDefs, attrsByAttrId.keySet());

        if (targetStatus == ProductStatus.ACTIVE && requiredFilled < requiredTotal) {
            throw CatalogException.of(ErrorCode.PRODUCT_INCOMPLETE_FOR_ACTIVE);
        }

        productMapper.applyComputedAttributes(
                product,
                requiredTotal,
                requiredFilled,
                attributeSynchronizer.buildJsonbMap(defByAttrId, attrsByAttrId)
        );
        return attrsByAttrId;
    }

    private Map<Long, ProductAttributeInput> indexAndValidateInputs(
            List<ProductAttributeInput> inputs,
            Map<Long, CategoryAttributeDto> defByAttrId
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return Map.of();
        }
        Map<Long, ProductAttributeInput> result = new LinkedHashMap<>();
        for (ProductAttributeInput input : inputs) {
            if (!defByAttrId.containsKey(input.attributeId())) {
                throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_FOR_CATEGORY, input.attributeId());
            }
            result.put(input.attributeId(), input);
        }
        return result;
    }
}