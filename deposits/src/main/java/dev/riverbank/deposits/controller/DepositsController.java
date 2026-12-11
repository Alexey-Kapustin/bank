package dev.riverbank.deposits.controller;

import dev.riverbank.deposits.dto.DepositApplicationRequest;
import dev.riverbank.deposits.dto.DepositContractResponse;
import dev.riverbank.deposits.service.DepositService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/deposits")
@RequiredArgsConstructor
public class DepositsController {
    private final DepositService service;

    @PostMapping
    public UUID open(
            Principal user,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody DepositApplicationRequest body) {
        return service.open(user.getName(), key, body);
    }

    @GetMapping
    public List<DepositContractResponse> list(Principal user) {
        return service.list(user.getName());
    }

    @PostMapping("/{id}/close")
    public UUID close(Principal user, @PathVariable UUID id, @RequestHeader("Idempotency-Key") UUID key) {
        return service.close(user.getName(), id, key);
    }

    @PostMapping("/{id}/cancel")
    public void cancel(Principal user, @PathVariable UUID id) {
        service.cancel(user.getName(), id);
    }
}
