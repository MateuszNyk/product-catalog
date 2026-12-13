package pl.empik.catalog.mapper;

import org.springframework.stereotype.Component;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.category.CategoryTreeNodeDto;
import pl.empik.catalog.entity.AttributeDefinition;
import pl.empik.catalog.entity.Category;
import pl.empik.catalog.entity.CategoryAttribute;

import java.util.List;

@Component
public class CategoryMapper {

    public CategoryTreeNodeDto toTreeNodeDto(Category category, List<CategoryTreeNodeDto> children) {
        return new CategoryTreeNodeDto(
                category.getId(),
                category.getName(),
                category.getPath(),
                category.getLevel(),
                children
        );
    }

    public CategoryAttributeDto toCategoryAttributeDto(CategoryAttribute binding, boolean inherited) {
        AttributeDefinition attr = binding.getAttribute();
        return new CategoryAttributeDto(
                attr.getId(),
                attr.getCode(),
                attr.getName(),
                attr.getDataType(),
                attr.isMultivalued(),
                binding.isRequired(),
                inherited
        );
    }

    public CategoryAttributeDto mergeCategoryAttributes(CategoryAttributeDto existing, CategoryAttributeDto incoming) {
        return new CategoryAttributeDto(
                existing.attributeId(),
                existing.code(),
                existing.name(),
                existing.dataType(),
                existing.multivalued(),
                existing.required() || incoming.required(),
                existing.inherited() && incoming.inherited()
        );
    }
}