package dev.riverbank.payments.controller;

import dev.riverbank.payments.dto.PaymentResponse;
import dev.riverbank.payments.dto.TransferRequest;
import dev.riverbank.payments.service.PaymentService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('customer')")
public class PaymentsController {
    private final PaymentService service;

    @PostMapping
    public UUID transfer(
            Principal user, @RequestHeader("Idempotency-Key") UUID key, @Valid @RequestBody TransferRequest body) {
        return service.transfer(user.getName(), key, body);
    }

    @GetMapping
    public List<PaymentResponse> list(Principal user) {
        return service.list(user.getName());
    }
}
