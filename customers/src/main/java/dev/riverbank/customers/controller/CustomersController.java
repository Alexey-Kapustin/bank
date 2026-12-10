package dev.riverbank.customers.controller;

import dev.riverbank.customers.dto.ProfileResponse;
import dev.riverbank.customers.dto.ProfileUpdateRequest;
import dev.riverbank.customers.service.CustomerProfileService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers/me")
@RequiredArgsConstructor
public class CustomersController {
    private final CustomerProfileService service;

    @GetMapping
    public ProfileResponse me(JwtAuthenticationToken user) {
        return service.me(user.getName(), user.getToken().getClaimAsString("preferred_username"));
    }

    @PutMapping
    public void edit(Principal user, @Valid @RequestBody ProfileUpdateRequest profile) {
        service.edit(user.getName(), profile);
    }
}
