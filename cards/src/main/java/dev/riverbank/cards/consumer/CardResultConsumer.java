package dev.riverbank.cards.consumer;

import dev.riverbank.cards.service.CardService;
import dev.riverbank.common.event.Movement;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CardResultConsumer {
    private final CardService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void finish(String payload) {
        service.finish(payload);
    }
}
