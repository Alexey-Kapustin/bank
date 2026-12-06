package dev.riverbank.notifications.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NoticeResponse(UUID operation, String ownerId, String kind, long amount, String status,
                             OffsetDateTime readAt, OffsetDateTime createdAt) {
}
