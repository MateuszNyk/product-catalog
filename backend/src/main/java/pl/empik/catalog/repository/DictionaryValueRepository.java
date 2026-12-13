package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.empik.catalog.entity.DictionaryValue;

public interface DictionaryValueRepository extends JpaRepository<DictionaryValue, Long> {

}
