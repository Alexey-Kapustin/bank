package dev.riverbank.deposits.repository;

import dev.riverbank.deposits.entity.DepositContract;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepositContractRepository extends JpaRepository<DepositContract, UUID> {
    List<DepositContract> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from DepositContract c where c.id = :id and c.customerId = :owner")
    Optional<DepositContract> lockOwned(@Param("id") UUID id, @Param("owner") String owner);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from DepositContract c where c.id = :id")
    Optional<DepositContract> lockById(@Param("id") UUID id);

    @Modifying
    @Query("""
            update DepositContract c set c.status = 'CANCEL_REQUESTED'
            where c.id = :id and c.customerId = :owner and c.status in ('OPENING', 'CANCEL_REQUESTED')
            """)
    int requestCancel(@Param("id") UUID id, @Param("owner") String owner);
}
