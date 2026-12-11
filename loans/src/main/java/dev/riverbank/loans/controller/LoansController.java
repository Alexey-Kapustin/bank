package dev.riverbank.loans.controller;

import dev.riverbank.loans.dto.LoanApplicationRequest;
import dev.riverbank.loans.dto.LoanContractResponse;
import dev.riverbank.loans.service.LoanService;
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
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoansController {
    private final LoanService service;

    @PostMapping
    public UUID open(
            Principal user,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody LoanApplicationRequest body) {
        return service.open(user.getName(), key, body);
    }

    @GetMapping
    public List<LoanContractResponse> list(Principal user) {
        return service.list(user.getName());
    }

    @PostMapping("/{id}/repay")
    public UUID close(Principal user, @PathVariable UUID id, @RequestHeader("Idempotency-Key") UUID key) {
        return service.close(user.getName(), id, key);
    }
}
