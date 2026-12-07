package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.LoginRequest;
import dev.riverbank.auth.dto.LoginResponse;
import dev.riverbank.identity.client.KeycloakTokenClient;
import dev.riverbank.identity.client.dto.KeycloakToken;
import dev.riverbank.identity.config.KeycloakProperties;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoginService {
    private final KeycloakTokenClient client;
    private final KeycloakProperties properties;
    private final String clientId;

    public LoginService(KeycloakTokenClient client, KeycloakProperties properties,
                        @Value("${keycloak.login-client-id}") String clientId) {
        this.client = client;
        this.properties = properties;
        this.clientId = clientId;
    }

    public LoginResponse login(LoginRequest request) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("code", request.code());
        form.add("code_verifier", request.codeVerifier());
        form.add("redirect_uri", request.redirectUri());

        KeycloakToken token;
        try {
            token = client.token(properties.realm(), form);
        } catch (FeignException.BadRequest exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Keycloak отклонил код авторизации");
        } catch (FeignException exception) {
            throw unavailable();
        }
        if (token == null || !StringUtils.hasText(token.accessToken())) {
            throw unavailable();
        }
        return new LoginResponse(token.accessToken(), token.expiresIn(), token.refreshToken(),
                token.refreshExpiresIn(), token.tokenType(), token.idToken());
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Не удалось получить токены Keycloak");
    }
}
