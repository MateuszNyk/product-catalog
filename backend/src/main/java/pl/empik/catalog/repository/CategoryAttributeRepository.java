package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.empik.catalog.entity.CategoryAttribute;

public interface CategoryAttributeRepository extends JpaRepository<CategoryAttribute, Long> {


}
