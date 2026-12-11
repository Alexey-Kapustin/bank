package dev.riverbank.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.auth.exception.AuthException;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.config.KeycloakProperties;
import feign.FeignException;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    private static final String REALM = "river";
    private static final RegisterRequest REQUEST =
            new RegisterRequest("ivan", "ivan@example.test", "Password-123", "Иван", "Иванов");

    @Mock
    private KeycloakAdminClient keycloak;

    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(
                keycloak, new KeycloakProperties("http://keycloak", REALM, "river-auth", "secret"));
    }

    @Test
    void registrationUsesOnlyCreateWhenKeycloakReturnsId() {
        when(keycloak.createUser(eq(REALM), any()))
                .thenReturn(ResponseEntity.created(URI.create("http://keycloak/admin/realms/river/users/user-7"))
                        .build());

        var response = service.register(REQUEST);

        assertEquals("user-7", response.id());
        assertEquals("ivan", response.username());
        verify(keycloak)
                .createUser(
                        eq(REALM),
                        argThat(user -> user.username().equals("ivan")
                                && user.email().equals("ivan@example.test")
                                && user.enabled()
                                && user.emailVerified()
                                && user.groups().equals(List.of("/customers"))
                                && user.credentials().size() == 1
                                && user.credentials().getFirst().value().equals("Password-123")));
        verifyNoMoreInteractions(keycloak);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"http://keycloak/admin/realms/river/users/", "invalid uri", "http://keycloak/"})
    void registrationLooksUpExactUsernameWhenLocationIsUnusable(String location) {
        var response = ResponseEntity.status(HttpStatus.CREATED);
        if (location != null) {
            response.header(HttpHeaders.LOCATION, location);
        }
        when(keycloak.createUser(eq(REALM), any())).thenReturn(response.build());
        when(keycloak.users(REALM, "ivan", null, null, true, 0, 1, true))
                .thenReturn(
                        List.of(new KeycloakUser("user-7", "ivan", "ivan@example.test", "Иван", "Иванов", true, true)));

        assertEquals("user-7", service.register(REQUEST).id());
        verify(keycloak).createUser(eq(REALM), any());
        verify(keycloak).users(REALM, "ivan", null, null, true, 0, 1, true);
        verifyNoMoreInteractions(keycloak);
    }

    @Test
    void registrationKeepsConflictAndHidesKeycloakDetails() {
        when(keycloak.createUser(eq(REALM), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Private upstream detail"));

        var error = assertThrows(AuthException.class, () -> service.register(REQUEST));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Имя пользователя или email уже заняты", error.getReason());
        verify(keycloak).createUser(eq(REALM), any());
        verifyNoMoreInteractions(keycloak);
    }

    @Test
    void registrationReturnsBadGatewayOnTransportFailure() {
        when(keycloak.createUser(eq(REALM), any())).thenThrow(FeignException.class);

        var error = assertThrows(AuthException.class, () -> service.register(REQUEST));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        verify(keycloak).createUser(eq(REALM), any());
        verifyNoMoreInteractions(keycloak);
    }
}
