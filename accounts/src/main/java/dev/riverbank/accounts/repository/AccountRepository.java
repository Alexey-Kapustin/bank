package dev.riverbank.accounts.repository;

import dev.riverbank.accounts.entity.BankAccount;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<BankAccount, UUID> {
    List<BankAccount> findByCustomerIdOrderById(String customerId);

    Optional<BankAccount> findByIdAndCustomerId(UUID id, String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BankAccount a where a.id in :ids order by a.id")
    List<BankAccount> lockByIds(@Param("ids") Collection<UUID> ids);
}
