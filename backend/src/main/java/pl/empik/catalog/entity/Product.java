package pl.empik.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Product extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String ean;

    @Column(nullable = false, length = 512)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    @Builder.Default
    private ProductStatus status = ProductStatus.DRAFT;

    @Column(name = "required_attributes_total", nullable = false)
    private int requiredAttributesTotal;

    @Column(name = "required_attributes_filled", nullable = false)
    private int requiredAttributesFilled;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes_json", columnDefinition = "jsonb", nullable = false)
    @Builder.Default
    private Map<String, Object> attributesJson = new HashMap<>();

    @Version
    @Column(nullable = false)
    private Long version;

}
