package dev.riverbank.auth.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "dev.riverbank.auth.client")
public class AuthFeignConfig {
}
