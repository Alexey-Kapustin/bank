package dev.riverbank.platform;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "outbox.enabled", havingValue = "true")
class OutboxMetrics {
    private final JdbcTemplate db;
    private volatile Sample sample = new Sample(Double.NaN, Double.NaN, Double.NaN);

    OutboxMetrics(JdbcTemplate db, MeterRegistry registry) {
        this.db = db;
        Gauge.builder("outbox.pending", this, metrics -> metrics.sample.pending())
                .register(registry);
        Gauge.builder("outbox.oldest.pending", this, metrics -> metrics.sample.oldestSeconds())
                .baseUnit("seconds")
                .register(registry);
        Gauge.builder("outbox.last.sample", this, metrics -> metrics.sample.timestampSeconds())
                .baseUnit("seconds")
                .register(registry);
    }

    @Scheduled(fixedDelayString = "${outbox.metrics.interval-ms:30000}")
    void sampleBacklog() {
        sample = db.queryForObject(
                """
                SELECT count(*), coalesce(extract(epoch FROM now() - min(created_at)), 0)
                FROM outbox WHERE published_at IS NULL
                """,
                (rs, row) ->
                        new Sample(rs.getLong(1), rs.getDouble(2), Instant.now().getEpochSecond()));
    }

    private record Sample(double pending, double oldestSeconds, double timestampSeconds) {}
}
