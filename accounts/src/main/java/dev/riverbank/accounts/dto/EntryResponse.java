package dev.riverbank.accounts.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EntryResponse(UUID operation, UUID account, long delta, String kind, OffsetDateTime createdAt) {
}
