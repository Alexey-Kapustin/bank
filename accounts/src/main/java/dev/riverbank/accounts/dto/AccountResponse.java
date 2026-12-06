package dev.riverbank.accounts.dto;

import java.util.UUID;

public record AccountResponse(UUID id, String ownerId, long balance, long reserved, long available) {
}
