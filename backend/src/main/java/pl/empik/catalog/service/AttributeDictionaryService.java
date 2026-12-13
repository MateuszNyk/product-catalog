package pl.empik.catalog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.empik.catalog.dto.attribute.AttributeSummaryDto;
import pl.empik.catalog.dto.attribute.CreateDictionaryValueRequest;
import pl.empik.catalog.dto.attribute.DictionaryValueDto;
import pl.empik.catalog.entity.AttributeDataType;
import pl.empik.catalog.entity.AttributeDefinition;
import pl.empik.catalog.entity.DictionaryValue;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.mapper.AttributeDictionaryMapper;
import pl.empik.catalog.repository.AttributeDefinitionRepository;
import pl.empik.catalog.repository.DictionaryValueRepository;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AttributeDictionaryService {

    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final DictionaryValueRepository dictionaryValueRepository;
    private final AttributeDictionaryMapper dictionaryMapper;

    @Transactional(readOnly = true)
    public List<AttributeSummaryDto> getDictionaryAttributes() {
        return attributeDefinitionRepository.findAll().stream()
                .map(dictionaryMapper::toAttributeSummaryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DictionaryValueDto> searchValues(Long attributeId, String query) {

        if (!attributeDefinitionRepository.existsById(attributeId)) {
            throw CatalogException.of(ErrorCode.ATTRIBUTE_NOT_FOUND, attributeId);
        }

        String normalizedQuery = (query == null) ? "" : query.trim().toLowerCase(Locale.ROOT);

        return dictionaryValueRepository.findByAttributeId(attributeId).stream()
                .filter(dv -> normalizedQuery.isEmpty() || dv.getNormalizedValue().contains(normalizedQuery))
                .map(dv -> dictionaryMapper.toDictionaryValueDto(dv, attributeId))
                .toList();
    }

    @Transactional
    public DictionaryValueDto addValue(Long attributeId, CreateDictionaryValueRequest request) {

        AttributeDefinition attribute = attributeDefinitionRepository.findById(attributeId)
                .orElseThrow(() -> CatalogException.of(ErrorCode.ATTRIBUTE_NOT_FOUND, attributeId));

        if (attribute.getDataType() != AttributeDataType.DICTIONARY) {
            throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_TYPE, attribute.getCode());
        }

        String rawText = request.valueText().trim();
        String normalized = rawText.toLowerCase(Locale.ROOT);

        return dictionaryValueRepository.findByAttributeIdAndNormalizedValue(attributeId, normalized)
                .map(existing -> dictionaryMapper.toDictionaryValueDto(existing, attributeId))
                .orElseGet(() -> {
                    DictionaryValue created = DictionaryValue.builder()
                            .attribute(attribute)
                            .valueText(rawText)
                            .normalizedValue(normalized)
                            .build();
                    DictionaryValue saved = dictionaryValueRepository.save(created);
                    return dictionaryMapper.toDictionaryValueDto(saved, attributeId);
                });
    }
}