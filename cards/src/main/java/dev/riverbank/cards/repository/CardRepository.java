package dev.riverbank.cards.repository;

import dev.riverbank.cards.entity.Card;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CardRepository extends JpaRepository<Card, UUID> {
    List<Card> findByCustomerIdOrderById(String customerId);

    Optional<Card> findByIdAndCustomerId(UUID id, String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.id = :id and c.customerId = :owner")
    Optional<Card> lockOwned(@Param("id") UUID id, @Param("owner") String owner);
}
