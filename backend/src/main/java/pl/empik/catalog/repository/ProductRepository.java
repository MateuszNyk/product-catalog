package pl.empik.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.empik.catalog.entity.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            WHERE p.id = :id
            """)
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    @Query(
            value = """
                    SELECT p.* FROM products p
                    JOIN categories c ON c.id = p.category_id
                    WHERE (:search IS NULL OR p.ean = :search OR p.name ILIKE CONCAT('%', :search, '%'))
                      AND (:categoryPathPrefix IS NULL OR c.path LIKE CONCAT(:categoryPathPrefix, '%'))
                      AND (:status IS NULL OR p.status = :status)
                      AND (:attributeJsonFilter IS NULL OR p.attributes_json @> CAST(:attributeJsonFilter AS jsonb))
                    """,
            countQuery = """
                    SELECT COUNT(*) FROM products p
                    JOIN categories c ON c.id = p.category_id
                    WHERE (:search IS NULL OR p.ean = :search OR p.name ILIKE CONCAT('%', :search, '%'))
                      AND (:categoryPathPrefix IS NULL OR c.path LIKE CONCAT(:categoryPathPrefix, '%'))
                      AND (:status IS NULL OR p.status = :status)
                      AND (:attributeJsonFilter IS NULL OR p.attributes_json @> CAST(:attributeJsonFilter AS jsonb))
                    """,
            nativeQuery = true
    )
    Page<Product> searchProducts(
            @Param("search") String search,
            @Param("categoryPathPrefix") String categoryPathPrefix,
            @Param("status") String status,
            @Param("attributeJsonFilter") String attributeJsonFilter,
            Pageable pageable
    );

    boolean existsByEan(String ean);

    boolean existsByEanAndIdNot(String ean, Long id);

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id IN :ids")
    List<Product> findAllByIdInWithCategory(@Param("ids") Collection<Long> ids);

    @Query(value = """
            SELECT p.id
            FROM products p
            WHERE (:search IS NULL OR p.name ILIKE CONCAT('%', :search, '%') OR p.ean ILIKE CONCAT('%', :search, '%'))
              AND (:categoryPathPrefix IS NULL OR p.category_id IN (
                  SELECT c.id FROM categories c WHERE c.path LIKE CONCAT(:categoryPathPrefix, '%')
              ))
              AND (:status IS NULL OR p.status = :status)
              AND (:attributeJsonFilter IS NULL OR p.attributes_json @> CAST(:attributeJsonFilter AS jsonb))
            ORDER BY p.id
            """, nativeQuery = true)
    List<Long> findMatchingIds(
            @Param("search") String search,
            @Param("categoryPathPrefix") String categoryPathPrefix,
            @Param("status") String status,
            @Param("attributeJsonFilter") String attributeJsonFilter
    );
}