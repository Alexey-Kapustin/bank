package dev.riverbank.cards.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import java.io.IOException;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Configuration
@EnableFeignClients(basePackages = "dev.riverbank.cards.client")
public class CardsFeignConfig {
    @Bean
    ErrorDecoder feignErrors(ObjectMapper json) {
        return (methodKey, response) -> {
            HttpStatus status = HttpStatus.resolve(response.status());
            String reason = "Сервис счетов отклонил запрос";
            JsonNode error = errorField(json, response);
            if (error != null && !error.asText().isBlank()) reason = error.asText();
            return new ResponseStatusException(status == null ? HttpStatus.BAD_GATEWAY : status, reason);
        };
    }

    private JsonNode errorField(ObjectMapper json, Response response) {
        if (response.body() == null) return null;
        try (var body = response.body().asInputStream()) {
            return json.readTree(body).get("error");
        } catch (IOException exception) {
            return null;
        }
    }
}
