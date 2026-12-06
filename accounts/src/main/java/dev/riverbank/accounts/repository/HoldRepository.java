package dev.riverbank.accounts.repository;

import dev.riverbank.accounts.entity.Hold;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HoldRepository extends JpaRepository<Hold, UUID> {
    @Modifying
    @Query("delete from Hold h where h.product = :product and h.account = :account and h.amount = :amount")
    int removeExact(@Param("product") UUID product, @Param("account") UUID account, @Param("amount") long amount);
}
