package ru.reservio;

import java.util.Optional;
import org.springframework.data.jpa.repository.*;

interface ResourceRepository extends JpaRepository<Resource, Long> {
    @Query(value = "select id from resource where id = :id for update", nativeQuery = true)
    Optional<Long> lockId(long id);
}
