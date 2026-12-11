package dev.riverbank.accounts.service;

import dev.riverbank.accounts.dto.AccountResponse;
import dev.riverbank.accounts.dto.EntryResponse;
import dev.riverbank.accounts.entity.BankAccount;
import dev.riverbank.accounts.exception.WelcomeGrantException;
import dev.riverbank.accounts.mapper.AccountMapper;
import dev.riverbank.accounts.mapper.EntryMapper;
import dev.riverbank.accounts.repository.AccountRepository;
import dev.riverbank.accounts.repository.EntryRepository;
import dev.riverbank.accounts.repository.WelcomeGrantRepository;
import dev.riverbank.common.event.Movement;
import dev.riverbank.platform.RequestKeys;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accounts;
    private final EntryRepository entries;
    private final WelcomeGrantRepository grants;
    private final LedgerService ledger;
    private final RequestKeys keys;
    private final AccountMapper accountMapper;
    private final EntryMapper entryMapper;

    @Transactional(readOnly = true)
    public List<AccountResponse> list(String owner) {
        return accounts.findByCustomerIdOrderById(owner).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @Transactional
    public UUID open(String owner, UUID key) {
        return keys.once(owner, key, "open-account", id -> {
            accounts.save(new BankAccount(id, owner));
            if (grants.insertIfAbsent(owner) == 1) {
                var welcome = Movement.request(
                        UUID.randomUUID(), id, "WELCOME", owner, Movement.TREASURY, id, BigDecimal.valueOf(10_000));
                if (!ledger.apply(welcome).equals("COMPLETED")) {
                    throw new WelcomeGrantException();
                }
            }
        });
    }

    @Transactional(readOnly = true)
    public List<EntryResponse> entries(String owner, UUID accountId) {
        if (accounts.findByIdAndCustomerId(accountId, owner).isEmpty()) return List.of();
        return entries.findTop100ByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(entryMapper::toResponse)
                .toList();
    }
}
