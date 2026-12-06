package dev.riverbank.notifications.consumer;

import dev.riverbank.common.event.Movement;
import dev.riverbank.notifications.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationConsumer {
    private final NotificationService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void receive(String payload) {
        service.receive(payload);
    }
}
