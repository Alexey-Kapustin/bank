package dev.riverbank.users.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.dto.KeycloakRole;
import dev.riverbank.identity.config.KeycloakProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AdminUsersServiceTest {
    private static final String REALM = "river";

    @Mock
    private KeycloakAdminClient keycloak;

    private AdminUsersService service() {
        var properties = new KeycloakProperties("http://keycloak", REALM, "river-auth", "secret");
        return new AdminUsersService(keycloak, properties);
    }

    @Test
    void replaceRolesKeepsSelfAsAdmin() {
        when(keycloak.realmRoles(REALM, "admin-1"))
                .thenReturn(List.of(new KeycloakRole("1", "admin")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().replaceRoles("admin-1", List.of("analyst"), "admin-1"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(keycloak, never()).removeRealmRoles(any(), any(), any());
    }

    @Test
    void replaceRolesAddsAndRemovesManagedRoles() {
        var analyst = new KeycloakRole("1", "analyst");
        var admin = new KeycloakRole("2", "admin");
        when(keycloak.realmRoles(REALM, "user-1")).thenReturn(List.of(analyst));
        when(keycloak.role(REALM, "admin")).thenReturn(admin);

        service().replaceRoles("user-1", List.of("admin"), "admin-1");

        verify(keycloak).removeRealmRoles(REALM, "user-1", List.of(analyst));
        verify(keycloak).addRealmRoles(REALM, "user-1", List.of(admin));
    }
}
