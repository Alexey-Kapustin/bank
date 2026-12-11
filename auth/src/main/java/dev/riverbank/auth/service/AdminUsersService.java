package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.UserDetails;
import dev.riverbank.auth.dto.UserSummary;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakRole;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.config.KeycloakProperties;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminUsersService {
    private static final Set<String> MANAGED_ROLES = Set.of("analyst", "admin");

    private final KeycloakAdminClient keycloak;
    private final KeycloakProperties properties;

    public List<UserSummary> listUsers(String search, int first, int max) {
        int pageStart = Math.max(first, 0);
        int pageSize = Math.min(Math.max(max, 1), 100);
        return keycloak
                .users(properties.realm(), null, null, blankToNull(search), null, pageStart, pageSize, true)
                .stream()
                .map(user ->
                        new UserSummary(user.id(), user.username(), user.email(), Boolean.TRUE.equals(user.enabled())))
                .toList();
    }

    public UserDetails user(String id) {
        KeycloakUser user = keycloak.user(properties.realm(), id);
        return new UserDetails(
                user.id(),
                user.username(),
                user.email(),
                user.firstName(),
                user.lastName(),
                Boolean.TRUE.equals(user.enabled()),
                roleNames(id));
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
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Нельзя снять роль admin с самого себя");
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
                .filter(role -> managedCurrent.stream()
                        .noneMatch(existing -> existing.name().equals(role.name())))
                .toList();
        if (!toRemove.isEmpty()) keycloak.removeRealmRoles(properties.realm(), userId, toRemove);
        if (!toAdd.isEmpty()) keycloak.addRealmRoles(properties.realm(), userId, toAdd);
    }

    private List<String> roleNames(String id) {
        return keycloak.realmRoles(properties.realm(), id).stream()
                .map(KeycloakRole::name)
                .sorted()
                .toList();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
