    package pl.empik.catalog.dto;

import pl.empik.catalog.entity.ProductStatus;

import java.time.OffsetDateTime;

    public record ProductListItemDto(
        Long id,
        String ean,
        String name,
        Long categoryId,
        String categoryPathName,
        ProductStatus status,
        int requiredAttributesFilled,
        int requiredAttributesTotal,
        OffsetDateTime updatedAt
) {
}