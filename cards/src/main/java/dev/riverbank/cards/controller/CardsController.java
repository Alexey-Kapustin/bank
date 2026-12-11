package dev.riverbank.cards.controller;

import dev.riverbank.cards.dto.CardResponse;
import dev.riverbank.cards.dto.CardSettingsRequest;
import dev.riverbank.cards.dto.IssueCardRequest;
import dev.riverbank.cards.dto.PurchaseRequest;
import dev.riverbank.cards.service.CardService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardsController {
    private final CardService service;

    @GetMapping
    public List<CardResponse> list(Principal user) {
        return service.list(user.getName());
    }

    @PostMapping
    public UUID issue(
            Principal user,
            @RequestHeader("Authorization") String bearer,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody IssueCardRequest body) {
        return service.issue(user.getName(), bearer, key, body);
    }

    @PutMapping("/{id}")
    public void settings(Principal user, @PathVariable UUID id, @Valid @RequestBody CardSettingsRequest body) {
        service.settings(user.getName(), id, body);
    }

    @PostMapping("/{id}/purchases")
    public UUID purchase(
            Principal user,
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody PurchaseRequest body) {
        return service.purchase(user.getName(), id, key, body);
    }
}
