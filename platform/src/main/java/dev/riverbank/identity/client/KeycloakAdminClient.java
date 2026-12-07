package dev.riverbank.identity.client;

import dev.riverbank.identity.client.dto.KeycloakRole;
import dev.riverbank.identity.client.dto.KeycloakUser;
import dev.riverbank.identity.client.dto.KeycloakUserRequest;
import dev.riverbank.identity.config.KeycloakAdminFeignConfig;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "keycloak-admin", url = "${keycloak.url}", configuration = KeycloakAdminFeignConfig.class)
public interface KeycloakAdminClient {
    @GetMapping("/admin/realms/{realm}/users")
    List<KeycloakUser> users(@PathVariable String realm,
                             @RequestParam(required = false) String username,
                             @RequestParam(required = false) String email,
                             @RequestParam(required = false) String search,
                             @RequestParam(required = false) Boolean exact,
                             @RequestParam(required = false) Integer first,
                             @RequestParam(required = false) Integer max,
                             @RequestParam(required = false) Boolean briefRepresentation);

    @GetMapping("/admin/realms/{realm}/users/{id}")
    KeycloakUser user(@PathVariable String realm, @PathVariable String id);

    @PostMapping("/admin/realms/{realm}/users")
    ResponseEntity<Void> createUser(@PathVariable String realm, @RequestBody KeycloakUserRequest user);

    @PutMapping("/admin/realms/{realm}/users/{id}/execute-actions-email")
    void executeActionsEmail(@PathVariable String realm, @PathVariable String id,
                             @RequestParam("lifespan") int lifespan,
                             @RequestBody List<String> actions);

    @GetMapping("/admin/realms/{realm}/roles/{name}")
    KeycloakRole role(@PathVariable String realm, @PathVariable String name);

    @GetMapping("/admin/realms/{realm}/users/{id}/role-mappings/realm")
    List<KeycloakRole> realmRoles(@PathVariable String realm, @PathVariable String id);

    @PostMapping("/admin/realms/{realm}/users/{id}/role-mappings/realm")
    void addRealmRoles(@PathVariable String realm, @PathVariable String id,
                       @RequestBody List<KeycloakRole> roles);

    @DeleteMapping("/admin/realms/{realm}/users/{id}/role-mappings/realm")
    void removeRealmRoles(@PathVariable String realm, @PathVariable String id,
                          @RequestBody List<KeycloakRole> roles);
}
