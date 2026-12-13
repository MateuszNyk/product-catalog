package pl.empik.catalog.dto.product;

import pl.empik.catalog.dto.attribute.DictionaryValueDto;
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