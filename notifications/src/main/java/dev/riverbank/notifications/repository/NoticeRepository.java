package dev.riverbank.notifications.repository;

import dev.riverbank.notifications.entity.Notice;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoticeRepository extends JpaRepository<Notice, UUID> {
    List<Notice> findByOwnerIdOrderByCreatedAtDesc(String ownerId);

    Optional<Notice> findByOperationAndOwnerId(UUID operation, String ownerId);

    @Modifying
    @Query(value = """
            INSERT INTO notices(operation, customer_id, kind, amount, status)
            VALUES (:operation, :ownerId, :kind, :amount, :status) ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("operation") UUID operation,
            @Param("ownerId") String ownerId,
            @Param("kind") String kind,
            @Param("amount") BigDecimal amount,
            @Param("status") String status);
}
