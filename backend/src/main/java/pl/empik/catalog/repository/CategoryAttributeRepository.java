package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.empik.catalog.entity.CategoryAttribute;

import java.util.List;

public interface CategoryAttributeRepository extends JpaRepository<CategoryAttribute, Long> {

    @Query("""
            SELECT ca FROM CategoryAttribute ca
            JOIN FETCH ca.attribute
            WHERE ca.category.id IN :categoryIds
            """)
    List<CategoryAttribute> findAllWithAttributeByCategoryIdIn(@Param("categoryIds") List<Long> categoryIds);
}