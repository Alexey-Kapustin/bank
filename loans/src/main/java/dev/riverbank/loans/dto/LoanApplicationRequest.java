package dev.riverbank.loans.dto;

import dev.riverbank.common.validation.Amount;
import dev.riverbank.common.validation.CustomerAccount;
import java.util.UUID;

public record LoanApplicationRequest(@CustomerAccount UUID account, @Amount long amount) {
}
