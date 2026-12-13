package pl.empik.catalog.dto.product;

import pl.empik.catalog.entity.ProductStatus;

import java.time.OffsetDateTime;
import java.util.List;

public record ProductDetailsDto(
        Long id,
        Long version,
        String ean,
        String name,
        Long categoryId,
        String categoryPathName,
        ProductStatus status,
        int requiredAttributesFilled,
        int requiredAttributesTotal,
        OffsetDateTime updatedAt,
        List<ProductAttributeValueDto> attributes
) {
}