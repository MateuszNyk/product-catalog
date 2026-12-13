package pl.empik.catalog.dto.attribute;

public record DictionaryValueDto(
        Long id,
        Long attributeId,
        String valueText
) {
}