package dev.riverbank.payments.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PaymentResponse(UUID id, String ownerId, UUID source, UUID target,
                              long amount, String status, OffsetDateTime createdAt) {
}
