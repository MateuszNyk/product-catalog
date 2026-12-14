package pl.empik.catalog.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pl.empik.catalog.entity.ProductStatus;

import java.util.List;

public record UpdateProductRequest(
        @NotNull(message = "Version is required for optimistic locking")
        Long version,

        @NotBlank(message = "EAN is required")
        @Size(max = 32, message = "EAN must not exceed 32 characters")
        String ean,

        @NotBlank(message = "Product name is required")
        @Size(max = 255, message = "Product name must not exceed 255 characters")
        String name,

        @NotNull(message = "Category ID is required")
        Long categoryId,

        @NotNull(message = "Status is required")
        ProductStatus status,

        @Valid
        List<ProductAttributeInput> attributes
) {
}