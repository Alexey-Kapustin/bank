package dev.riverbank.deposits.dto;

import java.math.BigDecimal;
import dev.riverbank.common.validation.Amount;
import dev.riverbank.common.validation.CustomerAccount;
import java.util.UUID;

public record DepositApplicationRequest(@CustomerAccount UUID account, @Amount BigDecimal amount) {
}
