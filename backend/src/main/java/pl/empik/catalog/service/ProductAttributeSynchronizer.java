package pl.empik.catalog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.product.ProductAttributeInput;
import pl.empik.catalog.entity.*;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.repository.DictionaryValueRepository;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ProductAttributeSynchronizer {

    private final DictionaryValueRepository dictionaryValueRepository;

    public List<DictionaryValue> resolveAndValidateDictionary(AttributeDefinition attr, List<Long> rawIds) {
        List<Long> dictIds = Optional.ofNullable(rawIds).orElse(List.of()).stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (dictIds.isEmpty()) {
            return List.of();
        }
        if (!attr.isMultivalued() && dictIds.size() > 1) {
            throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_VALUE, attr.getCode());
        }

        List<DictionaryValue> found = dictionaryValueRepository.findAllByIdInAndAttributeId(dictIds, attr.getId());
        if (found.size() != dictIds.size()) {
            throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_VALUE, attr.getCode());
        }
        return found;
    }

    public List<ProductAttribute> buildEntities(
            Product product,
            AttributeDefinition attr,
            ProductAttributeInput input,
            List<DictionaryValue> validatedDictValues
    ) {
        if (attr.getDataType() == AttributeDataType.DICTIONARY) {
            return validatedDictValues.stream()
                    .<ProductAttribute>map(dv -> ProductAttribute.builder()
                            .product(product)
                            .attribute(attr)
                            .dictionaryValue(dv)
                            .build())
                    .toList();
        }

        return normalizeScalar(input.rawValue())
                .map(raw -> List.<ProductAttribute>of(ProductAttribute.builder()
                        .product(product)
                        .attribute(attr)
                        .rawValue(raw)
                        .build()))
                .orElse(List.of());
    }

    public Map<String, Object> buildJsonbMap(
            Map<Long, CategoryAttributeDto> defByAttrId,
            Map<Long, List<ProductAttribute>> attrsByAttrId
    ) {
        Map<String, Object> jsonb = new LinkedHashMap<>();
        attrsByAttrId.forEach((attrId, values) -> {
            CategoryAttributeDto def = defByAttrId.get(attrId);
            if (def != null && !values.isEmpty()) {
                extractJsonValue(def, values).ifPresent(val -> jsonb.put(def.code(), val));
            }
        });
        return jsonb;
    }

    public int countRequiredFilled(Collection<CategoryAttributeDto> defs, Set<Long> filledAttrIds) {
        return (int) defs.stream()
                .filter(def -> def.required() && filledAttrIds.contains(def.attributeId()))
                .count();
    }

    private Optional<Object> extractJsonValue(CategoryAttributeDto def, List<ProductAttribute> values) {
        if (def.dataType() == AttributeDataType.DICTIONARY) {
            List<Long> ids = values.stream()
                    .map(ProductAttribute::getDictionaryValue)
                    .filter(Objects::nonNull)
                    .map(DictionaryValue::getId)
                    .toList();
            return ids.isEmpty() ? Optional.empty() : Optional.of(ids);
        }
        return normalizeScalar(values.getFirst().getRawValue()).map(v -> v);
    }

    private Optional<String> normalizeScalar(String rawValue) {
        return Optional.ofNullable(rawValue)
                .map(String::trim)
                .filter(s -> !s.isEmpty());
    }
}