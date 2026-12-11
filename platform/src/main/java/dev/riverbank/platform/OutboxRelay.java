package dev.riverbank.platform;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "outbox.enabled", havingValue = "true")
@RequiredArgsConstructor
public class OutboxRelay {
    private final JdbcTemplate db;
    private final KafkaTemplate<String, String> kafka;

    record Pending(UUID id, String topic, String key, String payload) {}

    @Scheduled(fixedDelayString = "${outbox.delay-ms:500}")
    @Transactional
    public void publish() {
        var rows = db.query(
                """
                SELECT id, topic, message_key, payload FROM outbox
                WHERE published_at IS NULL ORDER BY created_at, id
                LIMIT 20 FOR UPDATE SKIP LOCKED
                """,
                (rs, i) -> new Pending(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getString(4)));
        for (var row : rows) {
            kafka.send(row.topic(), row.key(), row.payload()).join();
            db.update("UPDATE outbox SET published_at=now() WHERE id=?", row.id());
        }
    }
}
