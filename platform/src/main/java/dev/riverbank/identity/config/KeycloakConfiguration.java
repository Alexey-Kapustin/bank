package dev.riverbank.identity.config;

import dev.riverbank.identity.client.KeycloakAdminClient;
import dev.riverbank.identity.client.KeycloakTokenClient;
import dev.riverbank.identity.service.KeycloakTokenService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(KeycloakProperties.class)
@EnableFeignClients(clients = {KeycloakAdminClient.class, KeycloakTokenClient.class})
@Import(KeycloakTokenService.class)
public class KeycloakConfiguration {
}
