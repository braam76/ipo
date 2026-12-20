package ru.reservio.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;
import ru.reservio.entity.Account;

public interface AccountRepository extends Repository<Account, Long> {
    @EntityGraph(attributePaths = "enterprise")
    Optional<Account> findByLoginAndActiveTrueAndEnterpriseActiveTrue(String login);
}
