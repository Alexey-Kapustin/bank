package dev.riverbank.loans.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LoanContractResponse(UUID id, String ownerId, UUID account, long principal, long interest,
                                   LocalDate dueOn, String status, String lastError,
                                   OffsetDateTime createdAt) {
}
