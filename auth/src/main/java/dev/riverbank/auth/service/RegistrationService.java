package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.dto.RegisterResponse;
import dev.riverbank.auth.exception.AuthException;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakCredential;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.client.dto.KeycloakUserRequest;
import dev.riverbank.identity.config.KeycloakProperties;
import feign.FeignException;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final KeycloakAdminClient keycloak;
    private final KeycloakProperties properties;

    public RegisterResponse register(RegisterRequest request) {
        String username = request.username().strip();
        var user = new KeycloakUserRequest(
                username,
                request.email().strip(),
                request.firstName().strip(),
                request.lastName().strip(),
                true,
                true,
                List.of(KeycloakCredential.password(request.password())),
                List.of("/customers"));
        Optional<String> id;
        try {
            var created = keycloak.createUser(properties.realm(), user);
            id = createdId(created.getHeaders().getFirst(HttpHeaders.LOCATION), username);
        } catch (ResponseStatusException exception) {
            throw AuthException.registrationFailure(exception.getStatusCode());
        } catch (FeignException exception) {
            throw AuthException.registrationUnavailable();
        }
        return new RegisterResponse(id.orElseThrow(AuthException::registrationUnavailable), username);
    }

    private Optional<String> createdId(String location, String username) {
        String id = idFromLocation(location);
        if (id != null) {
            return Optional.of(id);
        }
        return keycloak.users(properties.realm(), username, null, null, true, 0, 1, true).stream()
                .findFirst()
                .map(KeycloakUser::id)
                .filter(StringUtils::hasText);
    }

    private static String idFromLocation(String location) {
        if (location == null) {
            return null;
        }
        try {
            String path = URI.create(location).getPath();
            if (path == null) {
                return null;
            }
            int lastSlash = path.lastIndexOf('/');
            if (lastSlash >= 0 && path.substring(0, lastSlash).endsWith("/users")) {
                String id = path.substring(lastSlash + 1);
                return StringUtils.hasText(id) && !id.equals(".") && !id.equals("..") ? id : null;
            }
        } catch (IllegalArgumentException exception) {
            return null;
        }
        return null;
    }
}
