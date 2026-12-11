package dev.riverbank.analytics.config;

import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ClickHouseConfig {
    @Bean
    RestClient clickhouse(
            @Value("${clickhouse.url:http://clickhouse:8123}") String url,
            @Value("${clickhouse.user:river}") String username,
            @Value("${clickhouse.password:demo-clickhouse}") String password) {
        return RestClient.builder()
                .baseUrl(url)
                .defaultHeaders(headers -> headers.setBasicAuth(username, password, StandardCharsets.UTF_8))
                .build();
    }
}
