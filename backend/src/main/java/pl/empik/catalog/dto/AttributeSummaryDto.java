package pl.empik.catalog.dto;

import pl.empik.catalog.entity.AttributeDataType;

public record AttributeSummaryDto(
        Long id,
        String code,
        String name,
        AttributeDataType dataType,
        boolean multivalued
) {
}
