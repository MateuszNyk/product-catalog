package pl.empik.catalog.dto;

public record DictionaryValueDto(
        Long id,
        Long attributeId,
        String valueText
) {
}