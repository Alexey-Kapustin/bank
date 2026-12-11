package dev.riverbank.payments.service;

import dev.riverbank.common.event.Movement;
import dev.riverbank.common.rules.Rules;
import dev.riverbank.payments.dto.PaymentResponse;
import dev.riverbank.payments.dto.TransferRequest;
import dev.riverbank.payments.entity.Payment;
import dev.riverbank.payments.mapper.PaymentMapper;
import dev.riverbank.payments.repository.PaymentRepository;
import dev.riverbank.platform.Outbox;
import dev.riverbank.platform.RequestKeys;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository payments;
    private final RequestKeys keys;
    private final Outbox outbox;
    private final PaymentMapper mapper;

    @Transactional
    public UUID transfer(String owner, UUID key, TransferRequest body) {
        Rules.require(!body.source().equals(body.target()), "Счета должны различаться");
        String fingerprint = "TransferRequest[source=" + body.source() + ", target=" + body.target() + ", amount="
                + body.amount().setScale(2).toPlainString() + "]";
        return keys.once(owner, key, fingerprint, id -> {
            payments.save(new Payment(id, owner, body.source(), body.target(), body.amount(), "PROCESSING"));
            outbox.append(
                    Movement.COMMANDS,
                    Movement.request(id, id, "TRANSFER", owner, body.source(), body.target(), body.amount()));
        });
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> list(String owner) {
        return payments.findByCustomerIdOrderByCreatedAtDesc(owner).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public void finish(String payload) {
        var event = outbox.decode(payload);
        if (event.kind().equals("TRANSFER")) {
            payments.finishProcessing(event.operation(), event.status());
        }
    }
}
