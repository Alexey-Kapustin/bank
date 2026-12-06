package dev.riverbank.auth.service;

import dev.riverbank.auth.client.KeycloakAdminClient;
import dev.riverbank.auth.client.dto.KeycloakCredential;
import dev.riverbank.auth.client.dto.KeycloakRole;
import dev.riverbank.auth.client.dto.KeycloakUser;
import dev.riverbank.auth.client.dto.KeycloakUserRequest;
import dev.riverbank.auth.config.KeycloakProperties;
import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.dto.RegisterResponse;
import dev.riverbank.auth.dto.SessionResponse;
import dev.riverbank.auth.dto.UserDetails;
import dev.riverbank.auth.dto.UserSummary;
import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Set<String> MANAGED_ROLES = Set.of("analyst", "admin");
    private static final List<String> PASSWORD_RESET_ACTIONS = List.of("UPDATE_PASSWORD");

    private final KeycloakAdminClient keycloak;
    private final KeycloakProperties properties;
    private final ResetThrottle throttle;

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
                    properties.resetLifespan(), PASSWORD_RESET_ACTIONS);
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

    public List<UserSummary> listUsers(String search, int first, int max) {
        int pageStart = Math.max(first, 0);
        int pageSize = Math.min(Math.max(max, 1), 100);
        return keycloak.users(properties.realm(), null, null, blankToNull(search), null,
                        pageStart, pageSize, true).stream()
                .map(user -> new UserSummary(user.id(), user.username(), user.email(),
                        Boolean.TRUE.equals(user.enabled())))
                .toList();
    }

    public UserDetails user(String id) {
        KeycloakUser user = keycloak.user(properties.realm(), id);
        return new UserDetails(user.id(), user.username(), user.email(), user.firstName(), user.lastName(),
                Boolean.TRUE.equals(user.enabled()), roleNames(id));
    }

    public void replaceRoles(String userId, List<String> requestedRoles, String actorId) {
        List<String> roles = requestedRoles.stream().distinct().toList();
        for (String role : roles) {
            if (!MANAGED_ROLES.contains(role)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неизвестная роль: " + role);
            }
        }
        List<KeycloakRole> current = keycloak.realmRoles(properties.realm(), userId);
        List<String> currentNames = current.stream().map(KeycloakRole::name).toList();
        if (userId.equals(actorId) && currentNames.contains("admin") && !roles.contains("admin")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Нельзя снять роль admin с самого себя");
        }
        List<KeycloakRole> managedCurrent = current.stream()
                .filter(role -> MANAGED_ROLES.contains(role.name()))
                .toList();
        List<KeycloakRole> desired = roles.stream()
                .map(role -> keycloak.role(properties.realm(), role))
                .toList();
        List<KeycloakRole> toRemove = managedCurrent.stream()
                .filter(role -> !roles.contains(role.name()))
                .toList();
        List<KeycloakRole> toAdd = desired.stream()
                .filter(role -> managedCurrent.stream().noneMatch(existing -> existing.name().equals(role.name())))
                .toList();
        if (!toRemove.isEmpty()) keycloak.removeRealmRoles(properties.realm(), userId, toRemove);
        if (!toAdd.isEmpty()) keycloak.addRealmRoles(properties.realm(), userId, toAdd);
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

    private List<String> roleNames(String id) {
        return keycloak.realmRoles(properties.realm(), id).stream()
                .map(KeycloakRole::name)
                .sorted()
                .toList();
    }

    private static List<String> roles(Jwt jwt) {
        Object roles = jwt.getClaimAsMap("realm_access") == null
                ? null : jwt.getClaimAsMap("realm_access").get("roles");
        if (!(roles instanceof Collection<?> names)) return List.of();
        return names.stream().map(String::valueOf).sorted().toList();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
