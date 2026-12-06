package dev.riverbank.cards.repository;

import dev.riverbank.cards.entity.Purchase;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {
    @Modifying
    @Query("update Purchase p set p.status = :status where p.id = :id and p.status = 'PROCESSING'")
    int finishProcessing(@Param("id") UUID id, @Param("status") String status);
}
