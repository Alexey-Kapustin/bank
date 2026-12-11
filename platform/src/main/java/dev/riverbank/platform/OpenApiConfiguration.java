package dev.riverbank.platform;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {
    private static final String BEARER = "bearerAuth";
    private static final List<String> PUBLIC_AUTH_PATHS =
            List.of("/api/auth/login", "/api/auth/register", "/api/auth/password-reset");

    @Bean
    OpenAPI serviceApi(@Value("${spring.application.name:riverbank}") String service) {
        return new OpenAPI()
                .info(new Info().title(service))
                .servers(List.of(new Server().url("/")))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    @Bean
    OpenApiCustomizer publicAuthOperations() {
        return api -> PUBLIC_AUTH_PATHS.forEach(path -> {
            var item = api.getPaths().get(path);
            if (item != null && item.getPost() != null) {
                item.getPost().setSecurity(List.of());
            }
        });
    }
}
