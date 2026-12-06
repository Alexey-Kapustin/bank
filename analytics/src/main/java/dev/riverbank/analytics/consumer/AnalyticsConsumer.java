package dev.riverbank.analytics.consumer;

import dev.riverbank.analytics.service.AnalyticsService;
import dev.riverbank.common.event.Movement;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnalyticsConsumer {
    private final AnalyticsService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void receive(String payload) throws Exception {
        service.receive(payload);
    }
}
