package dev.riverbank.auth.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.auth.dto.RegisterRequest;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.config.KeycloakProperties;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    private static final String REALM = "river";

    @Mock
    private KeycloakAdminClient keycloak;

    @Mock
    private ResetThrottle throttle;

    private final KeycloakProperties properties =
            new KeycloakProperties("http://keycloak", REALM, "river-auth", "secret");

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(keycloak, properties, throttle, 900);
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(keycloak.users(eq(REALM), eq("anna"), any(), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of(user("user-1", "anna")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.register(register("anna", "anna@example.test")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(keycloak, never()).createUser(any(), any());
    }

    @Test
    void registerCreatesEnabledUserWithPassword() {
        when(keycloak.users(eq(REALM), eq("ivan"), any(), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of());
        when(keycloak.users(eq(REALM), any(), eq("ivan@example.test"), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of());
        when(keycloak.createUser(eq(REALM), any())).thenReturn(ResponseEntity
                .created(URI.create("http://keycloak/admin/realms/river/users/user-7")).build());

        var response = service.register(register("ivan", "ivan@example.test"));

        assertEquals("user-7", response.id());
        assertEquals("ivan", response.username());
        verify(keycloak).createUser(eq(REALM), argThat(user ->
                user.username().equals("ivan")
                        && user.email().equals("ivan@example.test")
                        && user.enabled()
                        && user.emailVerified()
                        && user.credentials().size() == 1
                        && user.credentials().get(0).value().equals("Password-123")));
    }

    @Test
    void passwordResetSendsUpdatePasswordEmail() {
        when(throttle.allow("anna")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("anna"), any(), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of(user("user-1", "anna")));

        service.requestPasswordReset(new PasswordResetRequest("anna"));

        verify(keycloak).executeActionsEmail(REALM, "user-1", 900, List.of("UPDATE_PASSWORD"));
    }

    @Test
    void passwordResetIgnoresUnknownUser() {
        when(throttle.allow("nobody")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("nobody"), any(), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of());
        when(keycloak.users(eq(REALM), any(), eq("nobody"), any(), eq(true), any(), any(), eq(true)))
                .thenReturn(List.of());

        service.requestPasswordReset(new PasswordResetRequest("nobody"));

        verify(keycloak, never()).executeActionsEmail(any(), any(), anyInt(), any());
    }

    @Test
    void passwordResetDoesNothingWhenThrottled() {
        when(throttle.allow("anna")).thenReturn(false);

        service.requestPasswordReset(new PasswordResetRequest("anna"));

        verifyNoInteractions(keycloak);
    }

    @Test
    void passwordResetHidesKeycloakFailures() {
        when(throttle.allow("anna")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("anna"), any(), any(), eq(true), any(), any(), eq(true)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        assertDoesNotThrow(() -> service.requestPasswordReset(new PasswordResetRequest("anna")));
    }

    private static RegisterRequest register(String username, String email) {
        return new RegisterRequest(username, email, "Password-123", "Иван", "Иванов");
    }

    private static KeycloakUser user(String id, String username) {
        return new KeycloakUser(id, username, username + "@example.test", "Имя", "Фамилия", true, true);
    }
}
