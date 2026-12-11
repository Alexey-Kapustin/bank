package dev.riverbank.deposits.dto;

import dev.riverbank.common.validation.Amount;
import dev.riverbank.common.validation.CustomerAccount;
import java.math.BigDecimal;
import java.util.UUID;

public record DepositApplicationRequest(
        @CustomerAccount UUID account, @Amount BigDecimal amount) {}
