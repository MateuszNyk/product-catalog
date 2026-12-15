package pl.empik.catalog.mapper;

import org.springframework.stereotype.Component;
import pl.empik.catalog.dto.attribute.DictionaryValueDto;
import pl.empik.catalog.dto.category.CategoryAttributeDto;
import pl.empik.catalog.dto.product.*;
import pl.empik.catalog.entity.Category;
import pl.empik.catalog.entity.Product;
import pl.empik.catalog.entity.ProductAttribute;
import pl.empik.catalog.entity.ProductStatus;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class ProductMapper {

    public ProductListItemDto toListItemDto(Product product, String categoryPathName) {
        return new ProductListItemDto(
                product.getId(),
                product.getEan(),
                product.getName(),
                product.getCategory().getId(),
                categoryPathName,
                product.getStatus(),
                product.getRequiredAttributesFilled(),
                product.getRequiredAttributesTotal(),
                product.getUpdatedAt()
        );
    }

    public ProductDetailsDto toDetailsDto(
            Product product,
            String categoryPathName,
            List<ProductAttributeValueDto> attributes
    ) {
        return new ProductDetailsDto(
                product.getId(),
                product.getVersion(),
                product.getEan(),
                product.getName(),
                product.getCategory().getId(),
                categoryPathName,
                product.getStatus(),
                product.getRequiredAttributesFilled(),
                product.getRequiredAttributesTotal(),
                product.getUpdatedAt(),
                attributes
        );
    }

    public ProductAttributeValueDto toAttributeValueDto(
            CategoryAttributeDto definition,
            List<ProductAttribute> storedValues
    ) {
        List<ProductAttribute> values = (storedValues == null) ? List.of() : storedValues;

        String rawValue = values.stream()
                .map(ProductAttribute::getRawValue)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        List<DictionaryValueDto> dictionaryValues = values.stream()
                .map(ProductAttribute::getDictionaryValue)
                .filter(Objects::nonNull)
                .map(dv -> new DictionaryValueDto(dv.getId(), definition.attributeId(), dv.getValueText()))
                .toList();

        return new ProductAttributeValueDto(
                definition.attributeId(),
                definition.code(),
                definition.name(),
                definition.dataType(),
                definition.multivalued(),
                definition.required(),
                definition.inherited(),
                rawValue,
                dictionaryValues
        );
    }

    public Product toNewEntity(CreateProductRequest request, Category category, String normalizedEan) {
        ProductStatus targetStatus = (request.status() != null) ? request.status() : ProductStatus.DRAFT;
        return Product.builder()
                .ean(normalizedEan)
                .name(request.name().trim())
                .category(category)
                .status(targetStatus)
                .attributesJson(Map.of())
                .build();
    }

    public void updateEntityFromRequest(
            Product product,
            UpdateProductRequest request,
            Category category,
            String normalizedEan
    ) {
        product.setEan(normalizedEan);
        product.setName(request.name().trim());
        product.setCategory(category);
        product.setStatus(request.status());
    }

    public void applyComputedAttributes(
            Product product,
            int requiredTotal,
            int requiredFilled,
            Map<String, Object> attributesJson
    ) {
        product.setRequiredAttributesTotal(requiredTotal);
        product.setRequiredAttributesFilled(requiredFilled);
        product.setAttributesJson(attributesJson);
    }

    public ProductAttribute copyAttribute(Product product, ProductAttribute source) {
        ProductAttribute copy = new ProductAttribute();
        copy.setProduct(product);
        copy.setAttribute(source.getAttribute());
        copy.setDictionaryValue(source.getDictionaryValue());
        copy.setRawValue(source.getRawValue());
        return copy;
    }
}