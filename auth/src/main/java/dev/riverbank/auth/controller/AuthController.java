package dev.riverbank.auth.controller;

import dev.riverbank.auth.dto.LoginRequest;
import dev.riverbank.auth.dto.LoginResponse;
import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.dto.RegisterResponse;
import dev.riverbank.auth.dto.SessionResponse;
import dev.riverbank.auth.service.LoginService;
import dev.riverbank.auth.service.PasswordResetService;
import dev.riverbank.auth.service.RegistrationService;
import dev.riverbank.auth.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    private final LoginService loginService;
    private final RegistrationService registrationService;
    private final PasswordResetService passwordResetService;
    private final SessionService sessionService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(loginService.login(request));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return registrationService.register(request);
    }

    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void passwordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordResetService.requestPasswordReset(request);
    }

    @GetMapping("/me")
    public SessionResponse me(JwtAuthenticationToken user) {
        return sessionService.currentSession(user);
    }
}
