package pl.empik.catalog.service.bulk;

import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.product.ProductAttributeInput;
import pl.empik.catalog.entity.AttributeDefinition;
import pl.empik.catalog.entity.Category;
import pl.empik.catalog.entity.DictionaryValue;
import pl.empik.catalog.entity.ProductStatus;
import pl.empik.catalog.service.CategoryService;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public record BulkContext(
        ProductStatus targetStatus,
        Category targetCategory,
        AttributeDefinition targetAttr,
        ProductAttributeInput attrInput,
        List<DictionaryValue> validatedDictValues,
        Map<Long, Map<Long, CategoryAttributeDto>> defsCache
) {
    public Map<Long, CategoryAttributeDto> getCategoryDefs(Long categoryId, CategoryService categoryService) {
        return defsCache.computeIfAbsent(categoryId, id ->
                categoryService.getEffectiveAttributes(id).stream()
                        .collect(Collectors.toMap(CategoryAttributeDto::attributeId, Function.identity()))
        );
    }
}