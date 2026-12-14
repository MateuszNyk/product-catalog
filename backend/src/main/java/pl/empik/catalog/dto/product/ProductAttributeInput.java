package pl.empik.catalog.dto.product;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ProductAttributeInput(
        @NotNull(message = "Attribute ID is required")
        Long attributeId,
        String rawValue,
        List<Long> dictionaryValueIds
) {
}