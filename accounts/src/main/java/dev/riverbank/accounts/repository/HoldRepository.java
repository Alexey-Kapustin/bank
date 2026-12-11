package dev.riverbank.accounts.repository;

import dev.riverbank.accounts.entity.Hold;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HoldRepository extends JpaRepository<Hold, UUID> {
    @Modifying
    @Query("delete from Hold h where h.product = :product and h.accountId = :accountId and h.amount = :amount")
    int removeExact(
            @Param("product") UUID product, @Param("accountId") UUID accountId, @Param("amount") BigDecimal amount);
}
