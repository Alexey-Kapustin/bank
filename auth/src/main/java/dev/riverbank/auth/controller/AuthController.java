package dev.riverbank.auth.controller;

import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.dto.RegisterResponse;
import dev.riverbank.auth.dto.SessionResponse;
import dev.riverbank.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void passwordReset(@Valid @RequestBody PasswordResetRequest request) {
        service.requestPasswordReset(request);
    }

    @GetMapping("/me")
    public SessionResponse me(JwtAuthenticationToken user) {
        return service.me(user);
    }
}
