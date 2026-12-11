package dev.riverbank.cards.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;

@Entity
@Table(name = "cards")
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Card {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "account", nullable = false)
    private UUID accountId;

    @Column(name = "last_four", nullable = false)
    private String lastFour;

    @Column(name = "blocked", nullable = false)
    private boolean blocked;

    @Column(name = "purchase_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal purchaseLimit;

    public Card(UUID id, String customerId, UUID accountId, String lastFour, BigDecimal purchaseLimit) {
        this.id = id;
        this.customerId = customerId;
        this.accountId = accountId;
        this.lastFour = lastFour;
        this.purchaseLimit = purchaseLimit;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (other == null) return false;
        Class<?> otherClass = other instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : other.getClass();
        Class<?> thisClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : getClass();
        if (thisClass != otherClass) return false;
        return id != null && Objects.equals(id, ((Card) other).getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }
}
