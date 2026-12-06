package dev.riverbank.cards.dto;

import dev.riverbank.common.validation.Amount;

public record CardSettingsRequest(boolean blocked, @Amount long limit) {
}
