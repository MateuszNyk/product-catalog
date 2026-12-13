package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.empik.catalog.entity.ProductAttribute;

import java.util.List;

public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, Long> {

    @Query("""
            SELECT pa FROM ProductAttribute pa
            JOIN FETCH pa.attribute
            LEFT JOIN FETCH pa.dictionaryValue
            WHERE pa.product.id = :productId
            """)
    List<ProductAttribute> findAllWithDetailsByProductId(@Param("productId") Long productId);
}