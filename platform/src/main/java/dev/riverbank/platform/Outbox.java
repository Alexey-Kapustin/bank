package dev.riverbank.platform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.riverbank.common.event.Movement;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "outbox.enabled", havingValue = "true")
@RequiredArgsConstructor
public class Outbox {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String topic, Movement event) {
        try {
            db.update(
                    "INSERT INTO outbox(id,topic,message_key,payload) VALUES(?,?,?,?)",
                    java.util.UUID.randomUUID(),
                    topic,
                    event.operation(),
                    json.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize ledger message", e);
        }
    }

    public Movement decode(String payload) {
        try {
            return json.readValue(payload, Movement.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid ledger message", e);
        }
    }
}
