package dev.riverbank.notifications.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NoticeResponse(
        UUID operation,
        String ownerId,
        String kind,
        BigDecimal amount,
        String status,
        OffsetDateTime readAt,
        OffsetDateTime createdAt) {}
