package dev.riverbank.loans.service;

import dev.riverbank.common.event.Movement;
import dev.riverbank.common.rules.Rules;
import dev.riverbank.loans.dto.LoanApplicationRequest;
import dev.riverbank.loans.dto.LoanContractResponse;
import dev.riverbank.loans.entity.LoanContract;
import dev.riverbank.loans.mapper.LoanContractMapper;
import dev.riverbank.loans.repository.LoanContractRepository;
import dev.riverbank.platform.Outbox;
import dev.riverbank.platform.RequestKeys;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoanService {
    private final LoanContractRepository contracts;
    private final RequestKeys keys;
    private final Outbox outbox;
    private final JdbcTemplate db;
    private final LoanContractMapper mapper;

    @Transactional
    public UUID open(String owner, UUID key, LoanApplicationRequest body) {
        return keys.once(owner, key, body.toString(), id -> {
            // Fixed 30-day term, ACT/365, nearest kopeck.
            long interest = (body.amount() * 24 * 30 + 18250) / 36500;
            var due = LocalDate.now(ZoneOffset.UTC).plusDays(30);
            boolean approved = body.amount() <= 10000000;
            String state = approved ? "OPENING" : "DECLINED";
            contracts.save(new LoanContract(id, owner, body.account(), body.amount(),
                    interest, due, state));
            if (!approved) return;
            outbox.append(Movement.COMMANDS, Movement.request(id, id, "LOAN_OPEN", owner,
                    Movement.TREASURY, body.account(), body.amount()));
        });
    }

    @Transactional(readOnly = true)
    public List<LoanContractResponse> list(String owner) {
        return contracts.findByOwnerIdOrderByCreatedAtDesc(owner).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public UUID close(String owner, UUID id, UUID key) {
        return keys.once(owner, key, "repay/" + id, op -> {
            LoanContract contract = contracts.lockOwned(id, owner).orElse(null);
            Rules.require(contract != null, "Договор недоступен");
            Rules.require("ACTIVE".equals(contract.getStatus()), "Договор должен быть активен");
            long total = contract.getPrincipal() + contract.getInterest();
            contract.setStatus("CLOSING");
            contract.setLastError(null);
            outbox.append(Movement.COMMANDS, Movement.request(op, id, "LOAN_REPAY", owner,
                    contract.getAccount(), Movement.TREASURY, total));
        });
    }

    @Transactional
    public void finish(String payload) {
        var event = outbox.decode(payload);
        if (!event.kind().startsWith("LOAN_")) return;
        if (db.update("INSERT INTO inbox VALUES(?) ON CONFLICT DO NOTHING", event.operation()) == 0) return;
        boolean success = event.status().equals("COMPLETED");
        String next = switch (event.kind()) {
            case "LOAN_OPEN" -> success ? "ACTIVE" : "DECLINED";
            case "LOAN_REPAY" -> success ? "CLOSED" : "ACTIVE";
            default -> throw new IllegalArgumentException(event.kind());
        };
        contracts.findById(event.product()).ifPresent(contract -> {
            contract.setStatus(next);
            contract.setLastError(success ? null : event.status());
        });
    }
}
