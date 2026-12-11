package dev.riverbank.analytics.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.riverbank.common.event.Movement;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private static final Set<String> NON_FINANCIAL = Set.of("DEPOSIT_RESERVE", "DEPOSIT_RELEASE");

    private final RestClient clickhouse;
    private final ObjectMapper json;

    public void receive(String payload) throws Exception {
        var event = json.readValue(payload, Movement.class);
        if (!event.status().equals("COMPLETED") || NON_FINANCIAL.contains(event.kind())) return;
        var row = Map.of(
                "operation", event.operation(), "kind", event.kind(), "amount", event.amount(), "millis", event.time());
        query("INSERT INTO default.movements FORMAT JSONEachRow\n" + json.writeValueAsString(row));
    }

    @PreAuthorize("hasRole('analyst')")
    public JsonNode report() throws Exception {
        return json.reader()
                .with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .readTree(query("""
                SELECT toDate(fromUnixTimestamp64Milli(millis), 'UTC') AS day, kind,
                       count() AS operations, sum(amount) AS total
                FROM default.movements FINAL GROUP BY day, kind ORDER BY day DESC, kind FORMAT JSON
                """))
                .get("data");
    }

    private String query(String sql) {
        return clickhouse
                .post()
                .uri("/")
                .contentType(MediaType.TEXT_PLAIN)
                .body(sql)
                .retrieve()
                .body(String.class);
    }
}
