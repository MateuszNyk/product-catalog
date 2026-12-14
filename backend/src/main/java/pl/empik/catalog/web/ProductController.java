package pl.empik.catalog.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.empik.catalog.dto.common.PageResponseDto;
import pl.empik.catalog.dto.product.*;
import pl.empik.catalog.service.ProductBulkUpdateService;
import pl.empik.catalog.service.ProductCommandService;
import pl.empik.catalog.service.ProductQueryService;

@RestController
@RequestMapping(ApiConstants.Products.BASE_PATH)
@RequiredArgsConstructor
@Tag(name = ApiConstants.Products.TAG_NAME, description = ApiConstants.Products.TAG_DESC)
public class ProductController {

    private final ProductQueryService productQueryService;
    private final ProductCommandService productCommandService;
    private final ProductBulkUpdateService productBulkUpdateService;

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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = ApiConstants.Products.CREATE_PRODUCT)
    public ProductDetailsDto createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productCommandService.createProduct(request);
    }

    @PutMapping(ApiConstants.Products.DETAILS_PATH)
    @Operation(summary = ApiConstants.Products.UPDATE_PRODUCT)
    public ProductDetailsDto updateProduct(
            @PathVariable Long productId,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return productCommandService.updateProduct(productId, request);
    }

    @PostMapping(ApiConstants.Products.BULK_UPDATE_PATH)
    @Operation(summary = ApiConstants.Products.BULK_UPDATE_PRODUCTS)
    public BulkUpdateResultDto bulkUpdateProducts(@Valid @RequestBody BulkUpdateProductsRequest request) {
        return productBulkUpdateService.bulkUpdate(request);
    }
}