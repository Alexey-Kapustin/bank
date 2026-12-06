package dev.riverbank.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "keycloak")
public record KeycloakProperties(String url, String realm, String clientId, String clientSecret,
                                 int resetLifespan) {
}
