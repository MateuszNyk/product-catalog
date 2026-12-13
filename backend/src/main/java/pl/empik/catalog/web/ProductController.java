package pl.empik.catalog.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;
import pl.empik.catalog.dto.common.PageResponseDto;
import pl.empik.catalog.dto.product.ProductDetailsDto;
import pl.empik.catalog.dto.product.ProductListFilter;
import pl.empik.catalog.dto.product.ProductListItemDto;
import pl.empik.catalog.service.ProductQueryService;

@RestController
@RequestMapping(ApiConstants.Products.BASE_PATH)
@RequiredArgsConstructor
@Tag(name = ApiConstants.Products.TAG_NAME, description = ApiConstants.Products.TAG_DESC)
public class ProductController {

    private final ProductQueryService productQueryService;

    @GetMapping
    @Operation(summary = ApiConstants.Products.SEARCH_PRODUCTS)
    public PageResponseDto<ProductListItemDto> searchProducts(
            @ParameterObject ProductListFilter filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return productQueryService.searchProducts(filter, page, size, sortBy, sortDir);
    }

    @GetMapping(ApiConstants.Products.DETAILS_PATH)
    @Operation(summary = ApiConstants.Products.GET_PRODUCT_DETAILS)
    public ProductDetailsDto getProductDetails(@PathVariable Long productId) {
        return productQueryService.getProductDetails(productId);
    }
}