package pl.empik.catalog.dto.product;

import jakarta.validation.Valid;
import pl.empik.catalog.entity.ProductStatus;

import java.util.List;

public record BulkUpdateProductsRequest(
        List<Long> productIds,
        ProductListFilter filter,
        ProductStatus status,
        Long categoryId,
        @Valid ProductAttributeInput attributeValue
) {
    public boolean hasAnyOperation() {
        return status != null || categoryId != null || attributeValue != null;
    }

    public boolean targetsByIds() {
        return productIds != null && !productIds.isEmpty();
    }
}