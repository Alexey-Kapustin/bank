package dev.riverbank.payments.consumer;

import dev.riverbank.common.event.Movement;
import dev.riverbank.payments.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentResultConsumer {
    private final PaymentService service;

    @KafkaListener(topics = Movement.RESULTS)
    public void finish(String payload) {
        service.finish(payload);
    }
}
