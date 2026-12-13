package pl.empik.catalog.mapper;

import org.springframework.stereotype.Component;
import pl.empik.catalog.dto.attribute.AttributeSummaryDto;
import pl.empik.catalog.dto.attribute.DictionaryValueDto;
import pl.empik.catalog.entity.AttributeDefinition;
import pl.empik.catalog.entity.DictionaryValue;

@Component
public class AttributeDictionaryMapper {

    public AttributeSummaryDto toAttributeSummaryDto(AttributeDefinition attr) {
        return new AttributeSummaryDto(
                attr.getId(),
                attr.getCode(),
                attr.getName(),
                attr.getDataType(),
                attr.isMultivalued()
        );
    }

    public DictionaryValueDto toDictionaryValueDto(DictionaryValue dv, Long attributeId) {
        return new DictionaryValueDto(
                dv.getId(),
                attributeId,
                dv.getValueText()
        );
    }
}