package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.dto.RegisterResponse;
import dev.riverbank.auth.dto.SessionResponse;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakCredential;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.client.dto.KeycloakUserRequest;
import dev.riverbank.identity.config.KeycloakProperties;
import java.net.URI;
import java.util.Collection;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
public class AuthService {
    private static final List<String> PASSWORD_RESET_ACTIONS = List.of("UPDATE_PASSWORD");

    private final KeycloakAdminClient keycloak;
    private final KeycloakProperties properties;
    private final ResetThrottle throttle;
    private final int resetLifespan;

    public AuthService(KeycloakAdminClient keycloak, KeycloakProperties properties, ResetThrottle throttle,
                       @Value("${keycloak.reset-lifespan}") int resetLifespan) {
        this.keycloak = keycloak;
        this.properties = properties;
        this.throttle = throttle;
        this.resetLifespan = resetLifespan;
    }

    public RegisterResponse register(RegisterRequest request) {
        String username = request.username().strip();
        String email = request.email().strip();
        if (!findByUsername(username).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Пользователь с таким именем уже существует");
        }
        if (!findByEmail(email).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Пользователь с таким email уже существует");
        }
        var user = new KeycloakUserRequest(username, email,
                request.firstName().strip(), request.lastName().strip(),
                true, true, List.of(KeycloakCredential.password(request.password())));
        ResponseEntity<Void> created = keycloak.createUser(properties.realm(), user);
        return new RegisterResponse(createdId(created, username), username);
    }

    public void requestPasswordReset(PasswordResetRequest request) {
        String identity = request.usernameOrEmail().strip();
        if (!throttle.allow(identity)) return;
        try {
            KeycloakUser user = findByIdentity(identity);
            if (user == null || user.email() == null || user.email().isBlank()) return;
            keycloak.executeActionsEmail(properties.realm(), user.id(),
                    resetLifespan, PASSWORD_RESET_ACTIONS);
        } catch (RuntimeException exception) {
            // The response must not reveal whether the account exists or the mail failed.
            log.warn("Не удалось отправить письмо сброса пароля", exception);
        }
    }

    public SessionResponse me(JwtAuthenticationToken token) {
        String username = token.getToken().getClaimAsString("preferred_username");
        String email = token.getToken().getClaimAsString("email");
        return new SessionResponse(token.getName(), username, email, roles(token.getToken()));
    }

    private List<KeycloakUser> findByUsername(String username) {
        return keycloak.users(properties.realm(), username, null, null, true, null, null, true);
    }

    private List<KeycloakUser> findByEmail(String email) {
        return keycloak.users(properties.realm(), null, email, null, true, null, null, true);
    }

    private KeycloakUser findByIdentity(String identity) {
        List<KeycloakUser> byUsername = findByUsername(identity);
        if (!byUsername.isEmpty()) return byUsername.get(0);
        List<KeycloakUser> byEmail = findByEmail(identity);
        return byEmail.isEmpty() ? null : byEmail.get(0);
    }

    private String createdId(ResponseEntity<Void> response, String username) {
        URI location = response.getHeaders().getLocation();
        if (location != null && location.getPath() != null && location.getPath().contains("/")) {
            return location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
        }
        return findByUsername(username).stream().findFirst()
                .map(KeycloakUser::id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Keycloak не вернул идентификатор пользователя"));
    }

    private static List<String> roles(Jwt jwt) {
        Object roles = jwt.getClaimAsMap("realm_access") == null
                ? null : jwt.getClaimAsMap("realm_access").get("roles");
        if (!(roles instanceof Collection<?> names)) return List.of();
        return names.stream().map(String::valueOf).sorted().toList();
    }
}
