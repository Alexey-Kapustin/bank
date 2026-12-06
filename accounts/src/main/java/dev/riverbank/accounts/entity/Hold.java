package dev.riverbank.accounts.entity;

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
@Table(name = "holds")
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Hold {
    @Id
    @Column(name = "product", nullable = false)
    private UUID product;

    @Column(name = "account", nullable = false)
    private UUID account;

    @Column(name = "amount", nullable = false)
    private long amount;

    public Hold(UUID product, UUID account, long amount) {
        this.product = product;
        this.account = account;
        this.amount = amount;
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
        return product != null && Objects.equals(product, ((Hold) other).getProduct());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }
}
