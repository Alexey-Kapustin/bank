package dev.riverbank.users;

import dev.riverbank.identity.config.KeycloakConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@Import(KeycloakConfiguration.class)
@SpringBootApplication(scanBasePackages = {"dev.riverbank.common", "dev.riverbank.platform", "dev.riverbank.users"})
public class UsersApplication {
    public static void main(String[] args) {
        SpringApplication.run(UsersApplication.class, args);
    }
}
