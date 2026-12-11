package dev.riverbank.common.event;

import java.math.BigDecimal;
import java.util.UUID;

/** Amounts are in major currency units (currently RUB), time is epoch milliseconds. */
public record Movement(
        UUID operation,
        UUID product,
        String kind,
        String owner,
        UUID source,
        UUID target,
        BigDecimal amount,
        String status,
        long time) {
    public static final String COMMANDS = "ledger.commands.v2";
    public static final String RESULTS = "ledger.results.v2";
    public static final UUID TREASURY = new UUID(0, 1);

    public static Movement request(
            UUID operation, UUID product, String kind, String owner, UUID source, UUID target, BigDecimal amount) {
        return new Movement(
                operation, product, kind, owner, source, target, amount, "PROCESSING", System.currentTimeMillis());
    }

    public Movement finish(String status) {
        return new Movement(
                operation, product, kind, owner, source, target, amount, status, System.currentTimeMillis());
    }
}
