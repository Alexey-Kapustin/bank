package dev.riverbank.cards.dto;

import dev.riverbank.common.validation.Amount;

public record PurchaseRequest(@Amount long amount) {
}
