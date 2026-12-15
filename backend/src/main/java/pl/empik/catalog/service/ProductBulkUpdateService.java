package pl.empik.catalog.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.product.BulkUpdateProductsRequest;
import pl.empik.catalog.dto.product.BulkUpdateResultDto;
import pl.empik.catalog.dto.product.ProductAttributeInput;
import pl.empik.catalog.dto.product.ProductListFilter;
import pl.empik.catalog.entity.*;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.mapper.ProductMapper;
import pl.empik.catalog.repository.AttributeDefinitionRepository;
import pl.empik.catalog.repository.CategoryRepository;
import pl.empik.catalog.repository.ProductAttributeRepository;
import pl.empik.catalog.repository.ProductRepository;
import pl.empik.catalog.service.bulk.BulkContext;
import pl.empik.catalog.service.bulk.ChunkBatch;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductBulkUpdateService {

    private static final int CHUNK_SIZE = 500;
    private static final int MAX_SAMPLE_ERRORS = 10;

    private final EntityManager entityManager;
    private final ProductRepository productRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final CategoryRepository categoryRepository;
    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final CategoryService categoryService;
    private final ProductAttributeSynchronizer attributeSynchronizer;
    private final ProductMapper productMapper;
    private final ProductQueryService productQueryService;

    @Transactional
    public BulkUpdateResultDto bulkUpdate(BulkUpdateProductsRequest request) {
        if (request == null || !request.hasAnyOperation()) {
            throw CatalogException.of(ErrorCode.INVALID_BULK_REQUEST);
        }

        List<Long> targetIds = resolveTargetProductIds(request);
        if (targetIds.isEmpty()) {
            return new BulkUpdateResultDto(0, 0, 0, List.of());
        }

        BulkContext ctx = prepareContext(request);
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < targetIds.size(); i += CHUNK_SIZE) {
            List<Long> chunkIds = targetIds.subList(i, Math.min(i + CHUNK_SIZE, targetIds.size()));
            ChunkBatch batch = processChunk(chunkIds, ctx, MAX_SAMPLE_ERRORS - errors.size());
            updated += batch.updated;
            skipped += batch.skipped;
            errors.addAll(batch.errors);
        }

        return new BulkUpdateResultDto(targetIds.size(), updated, skipped, errors);
    }

    private BulkContext prepareContext(BulkUpdateProductsRequest request) {
        Category targetCategory = (request.categoryId() != null)
                ? categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, request.categoryId()))
                : null;

        AttributeDefinition targetAttr = null;
        List<DictionaryValue> dictValues = List.of();
        if (request.attributeValue() != null) {
            ProductAttributeInput input = request.attributeValue();
            targetAttr = attributeDefinitionRepository.findById(input.attributeId())
                    .orElseThrow(() -> CatalogException.of(ErrorCode.ATTRIBUTE_NOT_FOUND, input.attributeId()));

            if (targetAttr.getDataType() == AttributeDataType.DICTIONARY) {
                dictValues = attributeSynchronizer.resolveAndValidateDictionary(targetAttr, input.dictionaryValueIds());
            } else if (input.rawValue() != null && !input.rawValue().isBlank()) {
                targetAttr.getDataType().validateScalar(input.rawValue().trim(), targetAttr.getCode());
            }
        }

        return new BulkContext(request.status(), targetCategory, targetAttr, request.attributeValue(), dictValues, new HashMap<>());
    }

    private ChunkBatch processChunk(List<Long> chunkIds, BulkContext ctx, int errorSlots) {
        List<Product> products = productRepository.findAllByIdInWithCategory(chunkIds);
        Map<Long, List<ProductAttribute>> attrsByProduct = productAttributeRepository
                .findAllByProductIdIn(chunkIds)
                .stream()
                .collect(Collectors.groupingBy(pa -> pa.getProduct().getId()));

        ChunkBatch batch = new ChunkBatch(errorSlots);
        for (Product product : products) {
            applyToProduct(product, attrsByProduct.getOrDefault(product.getId(), List.of()), ctx, batch);
        }

        if (!batch.idsToReplaceAttributes.isEmpty()) {
            productAttributeRepository.deleteAllByProductIdIn(batch.idsToReplaceAttributes);
            productAttributeRepository.flush();
            if (!batch.newAttributes.isEmpty()) {
                productAttributeRepository.saveAll(batch.newAttributes);
            }
        }
        if (!batch.productsToSave.isEmpty()) {
            productRepository.saveAll(batch.productsToSave);
        }

        entityManager.flush();
        entityManager.clear();

        return batch;
    }

    private void applyToProduct(
            Product product,
            List<ProductAttribute> existingAttrs,
            BulkContext ctx,
            ChunkBatch batch
    ) {
        Category effectiveCategory = (ctx.targetCategory() != null) ? ctx.targetCategory() : product.getCategory();
        Map<Long, CategoryAttributeDto> defs = ctx.getCategoryDefs(effectiveCategory.getId(), categoryService);

        if (ctx.targetAttr() != null && !defs.containsKey(ctx.targetAttr().getId())) {
            batch.recordSkipped(product.getEan(), ErrorCode.INVALID_ATTRIBUTE_FOR_CATEGORY.formatMessage(ctx.targetAttr().getCode()));
            return;
        }

        boolean categoryChanged = ctx.targetCategory() != null
                && !Objects.equals(product.getCategory().getId(), ctx.targetCategory().getId());

        Map<Long, List<ProductAttribute>> mergedAttrs = mergeAttributes(product, defs, existingAttrs, ctx);

        int reqTotal = (int) defs.values().stream().filter(CategoryAttributeDto::required).count();
        int reqFilled = attributeSynchronizer.countRequiredFilled(defs.values(), mergedAttrs.keySet());
        ProductStatus nextStatus = (ctx.targetStatus() != null) ? ctx.targetStatus() : product.getStatus();

        if (nextStatus == ProductStatus.ACTIVE && reqFilled < reqTotal) {
            batch.recordSkipped(product.getEan(), ErrorCode.PRODUCT_INCOMPLETE_FOR_ACTIVE.getMessageTemplate());
            return;
        }

        if (categoryChanged) {
            product.setCategory(ctx.targetCategory());
        }
        if (categoryChanged || ctx.targetAttr() != null) {
            batch.idsToReplaceAttributes.add(product.getId());
            mergedAttrs.values().forEach(batch.newAttributes::addAll);
        }

        product.setStatus(nextStatus);
        productMapper.applyComputedAttributes(product, reqTotal, reqFilled, attributeSynchronizer.buildJsonbMap(defs, mergedAttrs));
        batch.recordUpdated(product);
    }

    private Map<Long, List<ProductAttribute>> mergeAttributes(
            Product product,
            Map<Long, CategoryAttributeDto> defs,
            List<ProductAttribute> existing,
            BulkContext ctx
    ) {
        Map<Long, List<ProductAttribute>> result = new LinkedHashMap<>();
        for (ProductAttribute pa : existing) {
            Long attrId = pa.getAttribute().getId();
            if (defs.containsKey(attrId)) {
                result.computeIfAbsent(attrId, k -> new ArrayList<>())
                        .add(productMapper.copyAttribute(product, pa));
            }
        }
        if (ctx.targetAttr() != null) {
            List<ProductAttribute> built = attributeSynchronizer.buildEntities(
                    product, ctx.targetAttr(), ctx.attrInput(), ctx.validatedDictValues()
            );
            if (built.isEmpty()) {
                result.remove(ctx.targetAttr().getId());
            } else {
                result.put(ctx.targetAttr().getId(), built);
            }
        }
        return result;
    }

    private List<Long> resolveTargetProductIds(BulkUpdateProductsRequest request) {
        if (request.targetsByIds()) {
            return request.productIds().stream().filter(Objects::nonNull).distinct().toList();
        }
        ProductListFilter filter = request.filter();
        if (filter == null) {
            throw CatalogException.of(ErrorCode.INVALID_BULK_REQUEST);
        }
        String search = (filter.search() != null && !filter.search().isBlank()) ? filter.search().trim() : null;
        String pathPrefix = (filter.categoryId() != null)
                ? categoryRepository.findById(filter.categoryId())
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, filter.categoryId()))
                .getPath()
                : null;
        String status = (filter.status() != null) ? filter.status().name() : null;
        String attributeJsonFilter = productQueryService.buildAttributeJsonFilter(filter);
        return productRepository.findMatchingIds(search, pathPrefix, status, attributeJsonFilter);
    }
}