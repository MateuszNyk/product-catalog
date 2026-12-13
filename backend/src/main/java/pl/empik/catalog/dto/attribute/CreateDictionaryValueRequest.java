package pl.empik.catalog.dto.attribute;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDictionaryValueRequest(
        @NotBlank(message = "Dictionary value must not be blank")
        @Size(max = 512, message = "Dictionary value must not exceed 512 characters")
        String valueText
) {
}