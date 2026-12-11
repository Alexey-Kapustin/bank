package dev.riverbank.deposits.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DepositContractResponse(
        UUID id,
        String ownerId,
        UUID account,
        BigDecimal principal,
        BigDecimal interest,
        LocalDate dueOn,
        String status,
        String lastError,
        OffsetDateTime createdAt,
        BigDecimal accrued) {}
