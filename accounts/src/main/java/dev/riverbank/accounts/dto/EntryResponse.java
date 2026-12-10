package dev.riverbank.accounts.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record EntryResponse(UUID operation, UUID account, BigDecimal delta, String kind, OffsetDateTime createdAt) {
}
