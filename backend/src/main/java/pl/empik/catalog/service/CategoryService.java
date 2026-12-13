package pl.empik.catalog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.category.CategoryTreeNodeDto;
import pl.empik.catalog.entity.Category;
import pl.empik.catalog.entity.CategoryAttribute;
import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;
import pl.empik.catalog.mapper.CategoryMapper;
import pl.empik.catalog.repository.CategoryAttributeRepository;
import pl.empik.catalog.repository.CategoryRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryAttributeRepository categoryAttributeRepository;
    private final CategoryMapper categoryMapper;

    @Transactional(readOnly = true)
    public List<CategoryTreeNodeDto> getCategoryTree() {
        List<Category> allCategories = categoryRepository.findAllByOrderByLevelAscNameAsc();

        Map<Long, List<Category>> childrenByParentId = new HashMap<>();
        List<Category> roots = new ArrayList<>();

        for (Category category : allCategories) {
            if (category.getParent() == null) {
                roots.add(category);
            } else {
                childrenByParentId
                        .computeIfAbsent(category.getParent().getId(), k -> new ArrayList<>())
                        .add(category);
            }
        }

        return roots.stream()
                .map(root -> buildNode(root, childrenByParentId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryAttributeDto> getEffectiveAttributes(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> CatalogException.of(ErrorCode.CATEGORY_NOT_FOUND, categoryId));

        List<Long> ancestorIds = extractAncestorIds(category.getPath());
        List<CategoryAttribute> rawBindings = categoryAttributeRepository.findAllWithAttributeByCategoryIdIn(ancestorIds);

        Map<Long, Integer> depthOrder = new HashMap<>();
        for (int i = 0; i < ancestorIds.size(); i++) {
            depthOrder.put(ancestorIds.get(i), i);
        }
        rawBindings.sort(Comparator.comparingInt(ca -> depthOrder.getOrDefault(ca.getCategory().getId(), Integer.MAX_VALUE)));

        Map<Long, CategoryAttributeDto> mergedByAttrId = new LinkedHashMap<>();
        for (CategoryAttribute binding : rawBindings) {
            boolean inherited = !Objects.equals(binding.getCategory().getId(), categoryId);
            CategoryAttributeDto mapped = categoryMapper.toCategoryAttributeDto(binding, inherited);

            mergedByAttrId.merge(
                    mapped.attributeId(),
                    mapped,
                    categoryMapper::mergeCategoryAttributes
            );
        }

        return new ArrayList<>(mergedByAttrId.values());
    }

    @Transactional(readOnly = true)
    public String buildFullCategoryPathName(Category category) {
        List<Long> ancestorIds = extractAncestorIds(category.getPath());
        Map<Long, String> namesById = categoryRepository.findAllById(ancestorIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        String fullPath = buildFullCategoryPathName(category.getPath(), namesById);
        return fullPath.isEmpty() ? category.getName() : fullPath;
    }

    @Transactional(readOnly = true)
    public Map<Long, String> getAllCategoryNamesById() {
        return categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
    }

    public String buildFullCategoryPathName(String materializedPath, Map<Long, String> categoryNamesById) {
        return extractAncestorIds(materializedPath).stream()
                .map(categoryNamesById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" > "));
    }

    public List<Long> extractAncestorIds(String materializedPath) {
        if (materializedPath == null || materializedPath.isBlank()) {
            return List.of();
        }
        return Arrays.stream(materializedPath.split("/"))
                .filter(segment -> !segment.isBlank())
                .map(Long::parseLong)
                .toList();
    }

    private CategoryTreeNodeDto buildNode(Category current, Map<Long, List<Category>> childrenByParentId) {
        List<CategoryTreeNodeDto> children = childrenByParentId
                .getOrDefault(current.getId(), List.of())
                .stream()
                .map(child -> buildNode(child, childrenByParentId))
                .toList();

        return categoryMapper.toTreeNodeDto(current, children);
    }
}