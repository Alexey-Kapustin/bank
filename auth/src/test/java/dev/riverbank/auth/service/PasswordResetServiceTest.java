package dev.riverbank.auth.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.riverbank.auth.dto.PasswordResetRequest;
import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.config.KeycloakProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {
    private static final String REALM = "river";

    @Mock
    private KeycloakAdminClient keycloak;

    @Mock
    private ResetThrottle throttle;

    private final KeycloakProperties properties =
            new KeycloakProperties("http://keycloak", REALM, "river-auth", "secret");

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(keycloak, properties, throttle, 900);
    }

    @Test
    void passwordResetSendsUpdatePasswordEmail() {
        when(throttle.allowIdentity("anna")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("anna"), any(), any(), eq(true), eq(0), eq(1), eq(true)))
                .thenReturn(List.of(user("user-1", "anna")));
        when(throttle.allowUser("user-1")).thenReturn(true);

        service.requestPasswordReset(new PasswordResetRequest("anna"));

        verify(keycloak).executeActionsEmail(REALM, "user-1", 900, List.of("UPDATE_PASSWORD"));
    }

    @Test
    void passwordResetIgnoresUnknownUser() {
        when(throttle.allowIdentity("nobody")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("nobody"), any(), any(), eq(true), eq(0), eq(1), eq(true)))
                .thenReturn(List.of());
        when(keycloak.users(eq(REALM), any(), eq("nobody"), any(), eq(true), eq(0), eq(1), eq(true)))
                .thenReturn(List.of());

        service.requestPasswordReset(new PasswordResetRequest("nobody"));

        verify(keycloak, never()).executeActionsEmail(any(), any(), anyInt(), any());
    }

    @Test
    void passwordResetDoesNothingWhenThrottled() {
        when(throttle.allowIdentity("anna")).thenReturn(false);

        service.requestPasswordReset(new PasswordResetRequest("anna"));

        verifyNoInteractions(keycloak);
    }

    @Test
    void passwordResetHidesKeycloakFailures() {
        when(throttle.allowIdentity("anna")).thenReturn(true);
        when(keycloak.users(eq(REALM), eq("anna"), any(), any(), eq(true), eq(0), eq(1), eq(true)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        assertDoesNotThrow(() -> service.requestPasswordReset(new PasswordResetRequest("anna")));
    }

    private static KeycloakUser user(String id, String username) {
        return new KeycloakUser(id, username, username + "@example.test", "Имя", "Фамилия", true, true);
    }
}
