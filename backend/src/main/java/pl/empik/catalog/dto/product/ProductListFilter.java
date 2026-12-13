package pl.empik.catalog.dto.product;

import pl.empik.catalog.entity.ProductStatus;

public record ProductListFilter(
        String search,
        Long categoryId,
        ProductStatus status,
        String attributeCode,
        Long dictionaryValueId
) {
}