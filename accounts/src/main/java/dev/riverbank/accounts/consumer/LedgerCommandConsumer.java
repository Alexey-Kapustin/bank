package dev.riverbank.accounts.consumer;

import dev.riverbank.accounts.service.LedgerService;
import dev.riverbank.common.event.Movement;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LedgerCommandConsumer {
    private final LedgerService ledger;

    @KafkaListener(topics = Movement.COMMANDS)
    public void receive(String payload) {
        ledger.receive(payload);
    }
}
