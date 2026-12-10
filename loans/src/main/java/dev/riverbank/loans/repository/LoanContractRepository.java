package dev.riverbank.loans.repository;

import dev.riverbank.loans.entity.LoanContract;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanContractRepository extends JpaRepository<LoanContract, UUID> {
    List<LoanContract> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from LoanContract c where c.id = :id and c.customerId = :owner")
    Optional<LoanContract> lockOwned(@Param("id") UUID id, @Param("owner") String owner);
}
