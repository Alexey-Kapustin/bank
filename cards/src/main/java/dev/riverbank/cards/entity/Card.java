package dev.riverbank.cards.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

    @Column(name = "owner_id", nullable = false)
    private String ownerId;

    @Column(name = "account", nullable = false)
    private UUID account;

    @Column(name = "last_four", nullable = false)
    private String lastFour;

    @Column(name = "blocked", nullable = false)
    private boolean blocked;

    @Column(name = "purchase_limit", nullable = false)
    private long purchaseLimit;

    public Card(UUID id, String ownerId, UUID account, String lastFour, long purchaseLimit) {
        this.id = id;
        this.ownerId = ownerId;
        this.account = account;
        this.lastFour = lastFour;
        this.purchaseLimit = purchaseLimit;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (other == null) return false;
        Class<?> otherClass = other instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : other.getClass();
        Class<?> thisClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : getClass();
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
