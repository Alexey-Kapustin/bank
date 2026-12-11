package dev.riverbank.gateway;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import io.netty.util.NetUtil;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.IpAddressServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;

@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http, CorsConfigurationSource cors) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(spec -> spec.configurationSource(cors))
                .authorizeExchange(exchange -> exchange.pathMatchers(HttpMethod.GET, "/health")
                        .permitAll()
                        .pathMatchers(
                                HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**")
                        .permitAll()
                        .pathMatchers(
                                HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/password-reset")
                        .permitAll()
                        .anyExchange()
                        .authenticated())
                .oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${riverbank.cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        cors.setExposedHeaders(List.of(
                "X-RateLimit-Remaining",
                "X-RateLimit-Burst-Capacity",
                "X-RateLimit-Replenish-Rate",
                "X-RateLimit-Requested-Tokens"));
        cors.setMaxAge(600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    @Bean
    @Primary
    KeyResolver apiRateLimitKey(@Qualifier("clientIpRateLimitKey") KeyResolver clientIpRateLimitKey) {
        return exchange -> exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .map(token -> "subject:" + token.getName())
                .switchIfEmpty(clientIpRateLimitKey.resolve(exchange));
    }

    @Bean
    KeyResolver clientIpRateLimitKey(
            @Value("${riverbank.rate-limit.trusted-proxy-addresses:}") List<String> trustedAddresses) {
        var trustedProxies = trustedAddresses.stream()
                .filter(address -> !address.isBlank())
                .map(IpAddressServerWebExchangeMatcher::new)
                .toList();
        return exchange -> Flux.fromIterable(trustedProxies)
                .concatMap(proxy -> proxy.matches(exchange))
                .any(MatchResult::isMatch)
                .map(trusted -> {
                    if (trusted) {
                        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
                        if (forwarded != null
                                && (NetUtil.isValidIpV4Address(forwarded) || NetUtil.isValidIpV6Address(forwarded))) {
                            return "ip:" + forwarded;
                        }
                    }
                    var remote = exchange.getRequest().getRemoteAddress();
                    return "ip:" + (remote == null ? "unknown" : remote.getHostString());
                });
    }

    @Bean
    RouterFunction<ServerResponse> health() {
        return route().GET("/health", request -> ServerResponse.ok().bodyValue("UP"))
                .build();
    }
}
