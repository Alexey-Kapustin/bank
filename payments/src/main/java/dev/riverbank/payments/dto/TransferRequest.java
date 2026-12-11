package dev.riverbank.payments.dto;

import dev.riverbank.common.validation.Amount;
import dev.riverbank.common.validation.CustomerAccount;
import java.math.BigDecimal;
import java.util.UUID;

public record TransferRequest(
        @CustomerAccount UUID source,
        @CustomerAccount UUID target,
        @Amount BigDecimal amount) {}
