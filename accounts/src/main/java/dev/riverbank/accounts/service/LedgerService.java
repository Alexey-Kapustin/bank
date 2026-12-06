package dev.riverbank.accounts.service;

import dev.riverbank.accounts.entity.Account;
import dev.riverbank.accounts.entity.Entry;
import dev.riverbank.accounts.entity.Hold;
import dev.riverbank.accounts.repository.AccountRepository;
import dev.riverbank.accounts.repository.EntryRepository;
import dev.riverbank.accounts.repository.HoldRepository;
import dev.riverbank.common.event.Movement;
import dev.riverbank.platform.Outbox;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LedgerService {
    private final JdbcTemplate db;
    private final Outbox outbox;
    private final AccountRepository accounts;
    private final EntryRepository entries;
    private final HoldRepository holds;

    @Transactional
    public void receive(String payload) {
        Movement command = outbox.decode(payload);
        if (db.update("INSERT INTO inbox VALUES(?) ON CONFLICT DO NOTHING", command.operation()) == 0) return;
        String result = apply(command);
        outbox.append(Movement.RESULTS, command.finish(result));
    }

    public String apply(Movement command) {
        List<Account> locked = accounts.lockByIds(Arrays.asList(command.source(), command.target()));
        if (locked.size() != 2 || command.amount() <= 0) return "INVALID_ACCOUNT";

        Account source = locked.stream()
                .filter(account -> account.getId().equals(command.source()))
                .findFirst().orElse(null);
        Account target = locked.stream()
                .filter(account -> account.getId().equals(command.target()))
                .findFirst().orElse(null);
        if (source == null || target == null) return "INVALID_ACCOUNT";

        boolean allowed = switch (command.kind()) {
            case "TRANSFER" -> source.getOwnerId().equals(command.owner())
                    && !target.getId().equals(Movement.TREASURY);
            case "PURCHASE", "DEPOSIT_RESERVE", "DEPOSIT_CAPTURE", "DEPOSIT_RELEASE", "LOAN_REPAY" ->
                    source.getOwnerId().equals(command.owner()) && target.getId().equals(Movement.TREASURY);
            case "WELCOME", "LOAN_OPEN", "DEPOSIT_CLOSE" ->
                    source.getId().equals(Movement.TREASURY) && target.getOwnerId().equals(command.owner());
            default -> false;
        };
        if (!allowed) return "INVALID_ACCOUNT";

        if (command.kind().equals("DEPOSIT_CAPTURE") || command.kind().equals("DEPOSIT_RELEASE")) {
            int removed = holds.removeExact(command.product(), source.getId(), command.amount());
            if (removed != 1) return "INVALID_HOLD";
            source.setReserved(source.getReserved() - command.amount());
            if (command.kind().equals("DEPOSIT_RELEASE")) return "COMPLETED";
        } else if (!source.getId().equals(Movement.TREASURY) && source.getAvailable() < command.amount()) {
            return "INSUFFICIENT_FUNDS";
        }

        if (command.kind().equals("DEPOSIT_RESERVE")) {
            holds.save(new Hold(command.product(), source.getId(), command.amount()));
            source.setReserved(source.getReserved() + command.amount());
            return "COMPLETED";
        }

        post(command, source, -command.amount());
        post(command, target, command.amount());
        return "COMPLETED";
    }

    private void post(Movement command, Account account, long delta) {
        account.setBalance(account.getBalance() + delta);
        entries.save(new Entry(command.operation(), account.getId(), delta, command.kind()));
    }
}
