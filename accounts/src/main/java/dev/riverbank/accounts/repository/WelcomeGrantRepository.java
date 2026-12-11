package dev.riverbank.accounts.repository;

import dev.riverbank.accounts.entity.WelcomeGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WelcomeGrantRepository extends JpaRepository<WelcomeGrant, String> {
    @Modifying
    @Query(
            value = "INSERT INTO welcome_grants(customer_id) VALUES (:customerId) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int insertIfAbsent(@Param("customerId") String customerId);
}
