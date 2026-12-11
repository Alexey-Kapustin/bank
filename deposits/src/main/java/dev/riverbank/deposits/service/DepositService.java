package dev.riverbank.deposits.service;

import dev.riverbank.common.event.Movement;
import dev.riverbank.common.rules.Interest;
import dev.riverbank.common.rules.Rules;
import dev.riverbank.deposits.dto.DepositApplicationRequest;
import dev.riverbank.deposits.dto.DepositContractResponse;
import dev.riverbank.deposits.entity.DepositContract;
import dev.riverbank.deposits.mapper.DepositContractMapper;
import dev.riverbank.deposits.repository.DepositContractRepository;
import dev.riverbank.platform.Outbox;
import dev.riverbank.platform.RequestKeys;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DepositService {
    private final DepositContractRepository contracts;
    private final RequestKeys keys;
    private final Outbox outbox;
    private final JdbcTemplate db;
    private final DepositContractMapper mapper;

    @Transactional
    public UUID open(String owner, UUID key, DepositApplicationRequest body) {
        String fingerprint = "DepositApplicationRequest[account=" + body.account() + ", amount="
                + body.amount().setScale(2).toPlainString() + "]";
        return keys.once(owner, key, fingerprint, id -> {
            // Fixed 30-day term, ACT/365, nearest kopeck.
            BigDecimal interest = Interest.calculate(body.amount(), 12, 30);
            var due = LocalDate.now(ZoneOffset.UTC).plusDays(30);
            contracts.save(new DepositContract(id, owner, body.account(), body.amount(), interest, due, "OPENING"));
            outbox.append(
                    Movement.COMMANDS,
                    Movement.request(
                            id, id, "DEPOSIT_RESERVE", owner, body.account(), Movement.TREASURY, body.amount()));
        });
    }

    @Transactional(readOnly = true)
    public List<DepositContractResponse> list(String owner) {
        var today = LocalDate.now(ZoneOffset.UTC);
        return contracts.findByCustomerIdOrderByCreatedAtDesc(owner).stream()
                .peek(contract -> contract.setAccrued(accrued(contract, today)))
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public UUID close(String owner, UUID id, UUID key) {
        return keys.once(owner, key, "close/" + id, op -> {
            DepositContract contract = contracts.lockOwned(id, owner).orElse(null);
            Rules.require(contract != null, "Договор недоступен");
            Rules.require("ACTIVE".equals(contract.getStatus()), "Договор должен быть активен");
            BigDecimal total = LocalDate.now(ZoneOffset.UTC).isBefore(contract.getDueOn())
                    ? contract.getPrincipal()
                    : contract.getPrincipal().add(contract.getInterest());
            contract.setStatus("CLOSING");
            contract.setLastError(null);
            outbox.append(
                    Movement.COMMANDS,
                    Movement.request(
                            op, id, "DEPOSIT_CLOSE", owner, Movement.TREASURY, contract.getAccountId(), total));
        });
    }

    @Transactional
    public void cancel(String owner, UUID id) {
        Rules.require(contracts.requestCancel(id, owner) == 1, "Этап резервирования уже завершён");
    }

    @Transactional
    public void finish(String payload) {
        var event = outbox.decode(payload);
        if (!event.kind().startsWith("DEPOSIT_")) return;
        if (db.update("INSERT INTO inbox VALUES(?) ON CONFLICT DO NOTHING", event.operation()) == 0) return;
        boolean success = event.status().equals("COMPLETED");
        String next;
        if (event.kind().equals("DEPOSIT_RESERVE") && success) {
            DepositContract contract = contracts.lockById(event.product()).orElse(null);
            if (contract == null) return;
            boolean cancel = "CANCEL_REQUESTED".equals(contract.getStatus());
            String followUp = cancel ? "DEPOSIT_RELEASE" : "DEPOSIT_CAPTURE";
            next = cancel ? "RELEASING" : "FUNDING";
            outbox.append(
                    Movement.COMMANDS,
                    Movement.request(
                            UUID.randomUUID(),
                            event.product(),
                            followUp,
                            event.owner(),
                            event.source(),
                            event.target(),
                            event.amount()));
        } else {
            next = switch (event.kind()) {
                case "DEPOSIT_RESERVE" -> "DECLINED";
                case "DEPOSIT_CAPTURE" -> success ? "ACTIVE" : "REVIEW";
                case "DEPOSIT_RELEASE" -> success ? "CANCELLED" : "REVIEW";
                case "DEPOSIT_CLOSE" -> success ? "CLOSED" : "ACTIVE";
                default -> throw new IllegalArgumentException(event.kind());
            };
        }
        contracts.findById(event.product()).ifPresent(contract -> {
            contract.setStatus(next);
            contract.setLastError(success ? null : event.status());
        });
    }

    private BigDecimal accrued(DepositContract contract, LocalDate today) {
        long elapsed = ChronoUnit.DAYS.between(contract.getDueOn().minusDays(30), today);
        long days = Math.clamp(elapsed, 0, 30);
        return Interest.calculate(contract.getPrincipal(), 12, days);
    }
}
