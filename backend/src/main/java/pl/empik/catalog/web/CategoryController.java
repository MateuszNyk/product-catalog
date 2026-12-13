package pl.empik.catalog.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.category.CategoryTreeNodeDto;
import pl.empik.catalog.service.CategoryService;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.Categories.BASE_PATH)
@RequiredArgsConstructor
@Tag(name = ApiConstants.Categories.TAG_NAME, description = ApiConstants.Categories.TAG_DESC)
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping(ApiConstants.Categories.TREE_PATH)
    @Operation(summary = ApiConstants.Categories.GET_TREE)
    public List<CategoryTreeNodeDto> getCategoryTree() {
        return categoryService.getCategoryTree();
    }

    @GetMapping(ApiConstants.Categories.ATTRIBUTES_PATH)
    @Operation(summary = ApiConstants.Categories.GET_ATTRIBUTES)
    public List<CategoryAttributeDto> getEffectiveAttributes(@PathVariable Long categoryId) {
        return categoryService.getEffectiveAttributes(categoryId);
    }
}