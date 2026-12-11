package dev.riverbank.cards.dto;

import dev.riverbank.common.validation.Amount;
import java.math.BigDecimal;

public record PurchaseRequest(@Amount BigDecimal amount) {}
