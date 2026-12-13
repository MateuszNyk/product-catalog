package pl.empik.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Entity
@Table(
        name = "dictionary_values",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_dict_attr_norm_value",
                columnNames = {"attribute_id", "normalized_value"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class DictionaryValue extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attribute_id", nullable = false)
    private AttributeDefinition attribute;

    @Column(name = "value_text", nullable = false, length = 512)
    private String valueText;

    @Column(name = "normalized_value", nullable = false, length = 512)
    private String normalizedValue;
}
