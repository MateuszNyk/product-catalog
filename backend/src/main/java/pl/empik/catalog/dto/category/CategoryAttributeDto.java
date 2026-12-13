package pl.empik.catalog.dto.category;

import pl.empik.catalog.entity.AttributeDataType;

public record CategoryAttributeDto(
        Long attributeId,
        String code,
        String name,
        AttributeDataType dataType,
        boolean multivalued,
        boolean required,
        boolean inherited
) {
}