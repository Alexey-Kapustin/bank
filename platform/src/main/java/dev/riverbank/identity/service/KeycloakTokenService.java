package dev.riverbank.identity.service;

import dev.riverbank.identity.client.KeycloakTokenClient;
import dev.riverbank.identity.client.dto.KeycloakToken;
import dev.riverbank.identity.config.KeycloakProperties;
import feign.FeignException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class KeycloakTokenService {
    private final KeycloakTokenClient client;
    private final KeycloakProperties properties;

    private volatile String token;
    private volatile Instant expiresAt = Instant.EPOCH;

    public synchronized String adminToken() {
        if (token != null && Instant.now().isBefore(expiresAt)) return token;
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        try {
            KeycloakToken response = client.token(properties.realm(), form);
            if (response == null
                    || response.accessToken() == null
                    || response.accessToken().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Keycloak не вернул токен");
            }
            token = response.accessToken();
            expiresAt = Instant.now().plusSeconds(Math.max(30, response.expiresIn() - 30));
            return token;
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Не удалось получить токен Keycloak", exception);
        }
    }
}
