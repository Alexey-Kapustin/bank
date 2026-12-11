package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.config.KeycloakProperties;
import feign.FeignException;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
public class PasswordResetService {
    private static final List<String> RESET_ACTIONS = List.of("UPDATE_PASSWORD");

    private final KeycloakAdminClient keycloak;
    private final KeycloakProperties properties;
    private final ResetThrottle throttle;
    private final int resetLifespan;

    public PasswordResetService(
            KeycloakAdminClient keycloak,
            KeycloakProperties properties,
            ResetThrottle throttle,
            @Value("${keycloak.reset-lifespan}") int resetLifespan) {
        this.keycloak = keycloak;
        this.properties = properties;
        this.throttle = throttle;
        this.resetLifespan = resetLifespan;
    }

    public void requestPasswordReset(PasswordResetRequest request) {
        String identity = request.usernameOrEmail().strip();
        if (!throttle.allowIdentity(identity)) {
            return;
        }

        try {
            findUser(identity)
                    .filter(user -> StringUtils.hasText(user.id()) && StringUtils.hasText(user.email()))
                    .filter(user -> throttle.allowUser(user.id()))
                    .ifPresent(user ->
                            keycloak.executeActionsEmail(properties.realm(), user.id(), resetLifespan, RESET_ACTIONS));
        } catch (FeignException exception) {
            log.warn("Запрос сброса пароля в Keycloak завершился ошибкой, статус={}", exception.status());
        } catch (ResponseStatusException exception) {
            log.warn("Запрос сброса пароля в Keycloak завершился ошибкой, статус={}", exception.getStatusCode());
        }
    }

    private Optional<KeycloakUser> findUser(String identity) {
        return find(identity, null).or(() -> find(null, identity));
    }

    private Optional<KeycloakUser> find(String username, String email) {
        return keycloak.users(properties.realm(), username, email, null, true, 0, 1, true).stream()
                .findFirst();
    }
}
