package dev.riverbank.cards.client;

import java.math.BigDecimal;
import java.util.UUID;

/** Response model of the accounts service, as returned by GET /api/accounts. */
public record AccountSummary(UUID id, String ownerId, BigDecimal balance, BigDecimal reserved, BigDecimal available) {
}
