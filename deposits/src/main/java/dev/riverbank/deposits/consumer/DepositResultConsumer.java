package dev.riverbank.deposits.consumer;

import dev.riverbank.common.event.Movement;
import dev.riverbank.deposits.service.DepositService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DepositResultConsumer {
    private final DepositService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void finish(String payload) {
        service.finish(payload);
    }
}
