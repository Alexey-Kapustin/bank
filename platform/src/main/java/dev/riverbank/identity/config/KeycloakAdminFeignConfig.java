package dev.riverbank.identity.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.riverbank.identity.service.KeycloakTokenService;
import feign.RequestInterceptor;
import feign.Response;
import feign.codec.ErrorDecoder;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Feign configuration applied only to the Keycloak Admin client. */
public class KeycloakAdminFeignConfig {
    @Bean
    RequestInterceptor keycloakBearer(KeycloakTokenService tokens) {
        return template -> template.header("Authorization", "Bearer " + tokens.adminToken());
    }

    @Bean
    ErrorDecoder keycloakErrors() {
        ObjectMapper json = new ObjectMapper();
        return (methodKey, response) -> new ResponseStatusException(status(response), message(json, response));
    }

    private HttpStatus status(Response response) {
        return switch (response.status()) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_GATEWAY;
        };
    }

    private String message(ObjectMapper json, Response response) {
        if (response.body() == null) return "Keycloak отклонил запрос";
        try (var body = response.body().asInputStream()) {
            JsonNode error = json.readTree(body);
            for (String field : new String[] {"errorMessage", "error"}) {
                JsonNode value = error.get(field);
                if (value != null && !value.asText().isBlank()) return value.asText();
            }
        } catch (IOException ignored) {
            // Fall through to the generic message.
        }
        return "Keycloak отклонил запрос";
    }
}
