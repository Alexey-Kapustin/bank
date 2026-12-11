package dev.riverbank.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;

@Entity
@Table(name = "entries")
@IdClass(EntryId.class)
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Entry {
    @Id
    @Column(name = "operation", nullable = false)
    private UUID operation;

    @Id
    @Column(name = "account", nullable = false)
    private UUID accountId;

    @Column(name = "delta", nullable = false, precision = 19, scale = 2)
    private BigDecimal delta;

    @Column(name = "kind", nullable = false)
    private String kind;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    public Entry(UUID operation, UUID accountId, BigDecimal delta, String kind) {
        this.operation = operation;
        this.accountId = accountId;
        this.delta = delta;
        this.kind = kind;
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
        Entry entry = (Entry) other;
        return Objects.equals(operation, entry.getOperation()) && Objects.equals(accountId, entry.getAccountId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : Objects.hash(operation, accountId);
    }
}
