package dev.riverbank.loans.consumer;

import dev.riverbank.common.event.Movement;
import dev.riverbank.loans.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LoanResultConsumer {
    private final LoanService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void finish(String payload) {
        service.finish(payload);
    }
}
