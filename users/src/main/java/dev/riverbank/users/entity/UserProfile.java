package dev.riverbank.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;

@Entity
@Table(name = "profiles")
@Getter
@Setter
@NoArgsConstructor
@ToString
public class UserProfile {
    @Id
    @Column(name = "owner_id", nullable = false)
    private String ownerId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "contact", nullable = false)
    private String contact;

    public UserProfile(String ownerId, String displayName, String contact) {
        this.ownerId = ownerId;
        this.displayName = displayName;
        this.contact = contact;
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
        return ownerId != null && Objects.equals(ownerId, ((UserProfile) other).getOwnerId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }
}
