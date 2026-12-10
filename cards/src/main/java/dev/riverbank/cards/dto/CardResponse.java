package dev.riverbank.cards.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CardResponse(UUID id, String ownerId, UUID account, String lastFour,
                           boolean blocked, BigDecimal purchaseLimit) {
}
