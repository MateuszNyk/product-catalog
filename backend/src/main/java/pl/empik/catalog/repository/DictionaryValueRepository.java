package pl.empik.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.empik.catalog.entity.DictionaryValue;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DictionaryValueRepository extends JpaRepository<DictionaryValue, Long> {

    List<DictionaryValue> findByAttributeId(Long attributeId);

    Optional<DictionaryValue> findByAttributeIdAndNormalizedValue(Long attributeId, String normalizedValue);

    List<DictionaryValue> findAllByIdInAndAttributeId(Collection<Long> ids, Long attributeId);
}