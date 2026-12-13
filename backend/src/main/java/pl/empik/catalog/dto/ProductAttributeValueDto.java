package pl.empik.catalog.dto;

import pl.empik.catalog.entity.AttributeDataType;

import java.util.List;

public record ProductAttributeValueDto(
        Long attributeId,
        String code,
        String name,
        AttributeDataType dataType,
        boolean multivalued,
        boolean required,
        boolean inherited,
        String rawValue,
        List<DictionaryValueDto> dictionaryValues
) {
}