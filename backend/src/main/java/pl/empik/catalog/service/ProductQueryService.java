package pl.empik.catalog.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.common.PageResponseDto;
import pl.empik.catalog.dto.product.ProductAttributeValueDto;
import pl.empik.catalog.dto.product.ProductDetailsDto;
import pl.empik.catalog.dto.product.ProductListFilter;
import pl.empik.catalog.dto.product.ProductListItemDto;
import pl.empik.catalog.entity.Category;
import pl.empik.catalog.entity.Product;
import pl.empik.catalog.entity.ProductAttribute;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.mapper.ProductMapper;
import pl.empik.catalog.repository.CategoryRepository;
import pl.empik.catalog.repository.ProductAttributeRepository;
import pl.empik.catalog.repository.ProductRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductQueryService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "name", "name",
            "id", "id",
            "updatedAt", "updated_at",
            "updated_at", "updated_at"
    );

    private final ProductRepository productRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final ProductMapper productMapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public PageResponseDto<ProductListItemDto> searchProducts(
            ProductListFilter filter,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        String normalizedSearch = normalizeSearch(filter != null ? filter.search() : null);
        String categoryPathPrefix = resolveCategoryPathPrefix(filter != null ? filter.categoryId() : null);
        String statusValue = (filter != null && filter.status() != null) ? filter.status().name() : null;
        String attributeJsonFilter = buildAttributeJsonFilter(filter);

        Sort sort = resolveSort(sortBy, sortDir);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Product> productPage = productRepository.searchProducts(
                normalizedSearch,
                categoryPathPrefix,
                statusValue,
                attributeJsonFilter,
                pageable
        );

        Map<Long, Category> categoriesById = productPage.isEmpty()
                ? Map.of()
                : categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));

        Map<Long, String> categoryNamesById = categoriesById.values().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        Page<ProductListItemDto> mappedPage = productPage.map(product -> {
            Category cat = categoriesById.get(product.getCategory().getId());
            String fullPath = (cat != null)
                    ? categoryService.buildFullCategoryPathName(cat.getPath(), categoryNamesById)
                    : "—";
            return productMapper.toListItemDto(product, fullPath);
        });

        return PageResponseDto.from(mappedPage);
    }

    public String buildAttributeJsonFilter(ProductListFilter filter) {
        if (filter == null || filter.attributeCode() == null || filter.attributeCode().isBlank() || filter.dictionaryValueId() == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(
                    Map.of(filter.attributeCode().trim(), List.of(filter.dictionaryValueId()))
            );
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid attribute filter", e);
        }
    }

    @Transactional(readOnly = true)
    public ProductDetailsDto getProductDetails(Long productId) {
        Product product = productRepository.findByIdWithCategory(productId)
                .orElseThrow(() -> CatalogException.of(ErrorCode.PRODUCT_NOT_FOUND, productId));

        Category category = product.getCategory();
        String fullCategoryPath = categoryService.buildFullCategoryPathName(category);

        List<CategoryAttributeDto> effectiveAttributes = categoryService.getEffectiveAttributes(category.getId());
        List<ProductAttribute> storedAttributes = productAttributeRepository.findAllWithDetailsByProductId(productId);

        Map<Long, List<ProductAttribute>> valuesByAttributeId = storedAttributes.stream()
                .collect(Collectors.groupingBy(pa -> pa.getAttribute().getId()));

        List<ProductAttributeValueDto> mergedAttributes = effectiveAttributes.stream()
                .map(def -> productMapper.toAttributeValueDto(def, valuesByAttributeId.get(def.attributeId())))
                .toList();

        return productMapper.toDetailsDto(product, fullCategoryPath, mergedAttributes);
    }

    private String normalizeSearch(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        return search.trim();
    }

    private String resolveCategoryPathPrefix(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, categoryId));
        return category.getPath();
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        String column = SORT_COLUMNS.getOrDefault(sortBy, "updated_at");

        return "id".equals(column)
                ? Sort.by(direction, "id")
                : Sort.by(
                new Sort.Order(direction, column),
                new Sort.Order(direction, "id")
        );
    }
}