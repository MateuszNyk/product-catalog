package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.empik.catalog.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

}
