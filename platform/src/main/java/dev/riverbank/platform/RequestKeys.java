package dev.riverbank.platform;

import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name = "outbox.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RequestKeys {
    private final JdbcTemplate db;

    @Transactional(propagation = Propagation.MANDATORY)
    public UUID once(String owner, UUID key, String fingerprint, Consumer<UUID> create) {
        var id = UUID.randomUUID();
        int inserted = db.update("""
                INSERT INTO request_keys(customer_id,request_key,fingerprint,resource_id)
                VALUES(?,?,?,?) ON CONFLICT DO NOTHING
                """, owner, key, fingerprint, id);
        if (inserted == 1) {
            create.accept(id);
            return id;
        }
        var previous = db.queryForMap("SELECT * FROM request_keys WHERE customer_id=? AND request_key=?", owner, key);
        if (!fingerprint.equals(previous.get("fingerprint"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ключ уже использован для другой операции");
        }
        return (UUID) previous.get("resource_id");
    }
}
