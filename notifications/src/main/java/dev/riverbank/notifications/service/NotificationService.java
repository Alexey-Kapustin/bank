package dev.riverbank.notifications.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.riverbank.common.event.Movement;
import dev.riverbank.notifications.dto.NoticeResponse;
import dev.riverbank.notifications.entity.Notice;
import dev.riverbank.notifications.mapper.NoticeMapper;
import dev.riverbank.notifications.repository.NoticeRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NoticeRepository notices;
    private final NoticeMapper mapper;
    private final ObjectMapper json;

    @Transactional
    public void receive(String payload) {
        Movement event;
        try {
            event = json.readValue(payload, Movement.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid ledger message", exception);
        }
        if (event.kind().equals("DEPOSIT_RESERVE") && event.status().equals("COMPLETED")) return;
        notices.insertIfAbsent(event.operation(), event.owner(), event.kind(), event.amount(), event.status());
    }

    @Transactional(readOnly = true)
    public List<NoticeResponse> list(String owner) {
        return notices.findByOwnerIdOrderByCreatedAtDesc(owner).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public void markRead(String owner, UUID id) {
        notices.findByOperationAndOwnerId(id, owner).ifPresent(notice -> {
            if (notice.getReadAt() == null) {
                notice.setReadAt(OffsetDateTime.now(ZoneOffset.UTC));
            }
        });
    }
}
