package dev.riverbank.accounts.controller;

import dev.riverbank.accounts.dto.AccountResponse;
import dev.riverbank.accounts.dto.EntryResponse;
import dev.riverbank.accounts.service.AccountService;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('customer')")
public class AccountsController {
    private final AccountService service;

    @GetMapping
    public List<AccountResponse> list(Principal user) {
        return service.list(user.getName());
    }

    @PostMapping
    public UUID open(Principal user, @RequestHeader("Idempotency-Key") UUID key) {
        return service.open(user.getName(), key);
    }

    @GetMapping("/{id}/entries")
    public List<EntryResponse> entries(Principal user, @PathVariable UUID id) {
        return service.entries(user.getName(), id);
    }
}
