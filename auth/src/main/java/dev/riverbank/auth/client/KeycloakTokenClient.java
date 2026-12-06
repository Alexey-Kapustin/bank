package dev.riverbank.auth.client;

import dev.riverbank.auth.client.dto.KeycloakToken;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "keycloak-token", url = "${keycloak.url}")
public interface KeycloakTokenClient {
    @PostMapping(value = "/realms/{realm}/protocol/openid-connect/token",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    KeycloakToken clientCredentials(@PathVariable String realm,
                                    @RequestBody MultiValueMap<String, String> form);
}
