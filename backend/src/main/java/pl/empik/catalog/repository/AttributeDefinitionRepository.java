package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.empik.catalog.entity.AttributeDefinition;

public interface AttributeDefinitionRepository extends JpaRepository<AttributeDefinition, Long> {

}
