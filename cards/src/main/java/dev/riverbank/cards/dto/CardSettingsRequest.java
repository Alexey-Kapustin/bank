package dev.riverbank.cards.dto;

import java.math.BigDecimal;
import dev.riverbank.common.validation.Amount;

public record CardSettingsRequest(boolean blocked, @Amount BigDecimal limit) {
}
