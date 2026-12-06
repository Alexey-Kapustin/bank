package dev.riverbank.notifications.controller;

import dev.riverbank.notifications.dto.NoticeResponse;
import dev.riverbank.notifications.service.NotificationService;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationsController {
    private final NotificationService service;

    @GetMapping
    public List<NoticeResponse> list(Principal user) {
        return service.list(user.getName());
    }

    @PutMapping("/{id}/read")
    public void markRead(Principal user, @PathVariable UUID id) {
        service.markRead(user.getName(), id);
    }
}
