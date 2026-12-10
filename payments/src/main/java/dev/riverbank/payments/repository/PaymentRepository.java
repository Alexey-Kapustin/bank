package dev.riverbank.payments.repository;

import dev.riverbank.payments.entity.Payment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    @Modifying
    @Query("update Payment p set p.status = :status where p.id = :id and p.status = 'PROCESSING'")
    int finishProcessing(@Param("id") UUID id, @Param("status") String status);
}
