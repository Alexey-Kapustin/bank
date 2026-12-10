package dev.riverbank.accounts.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(UUID id, String ownerId, BigDecimal balance, BigDecimal reserved, BigDecimal available) {
}
