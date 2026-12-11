package dev.riverbank.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayTest {
    private static final String ISSUER = "http://localhost/realms/test";
    private static final List<HttpServer> servers = new ArrayList<>();
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final RSAKey key = signingKey();

    @LocalServerPort
    int port;

    @MockitoBean
    RedisRateLimiter limiter;

    @BeforeEach
    void allowRequests() {
        when(limiter.isAllowed(anyString(), anyString()))
                .thenReturn(Mono.just(new RateLimiter.Response(true, Map.of())));
    }

    private static RSAKey signingKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (var stream = exchange.getResponseBody()) {
            stream.write(bytes);
        }
    }

    private static String serve(com.sun.net.httpserver.HttpHandler handler) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", handler);
        server.start();
        servers.add(server);
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @DynamicPropertySource
    static void backends(DynamicPropertyRegistry properties) throws IOException {
        var jwks = serve(exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            reply(exchange, 200, new JWKSet(key.toPublicJWK()).toString());
        });
        properties.add("JWKS", () -> jwks);
        properties.add("ISSUER", () -> ISSUER);
        for (String service : List.of(
                "auth",
                "customers",
                "accounts",
                "payments",
                "cards",
                "loans",
                "deposits",
                "notifications",
                "analytics")) {
            String address = serve(exchange -> {
                if (exchange.getRequestMethod().equals("POST")) {
                    var headers = exchange.getRequestHeaders();
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    reply(
                            exchange,
                            202,
                            String.join(
                                    "\n",
                                    service,
                                    exchange.getRequestURI().toASCIIString(),
                                    headers.getFirst("Authorization"),
                                    headers.getFirst("Idempotency-Key"),
                                    body));
                } else {
                    reply(exchange, 200, service + " " + exchange.getRequestURI());
                }
            });
            properties.add(service.toUpperCase(Locale.ROOT) + "_URL", () -> address);
        }
    }

    @AfterAll
    static void shutdown() {
        servers.forEach(server -> server.stop(0));
    }

    private String jwt(String issuer, String audience) throws Exception {
        var claims = new JWTClaimsSet.Builder()
                .subject("anna")
                .issuer(issuer)
                .audience(audience)
                .expirationTime(Date.from(Instant.now().plusSeconds(120)))
                .build();
        var signed = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        signed.sign(new RSASSASigner(key));
        return signed.serialize();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "auth",
                "customers",
                "accounts",
                "payments",
                "cards",
                "loans",
                "deposits",
                "notifications",
                "analytics"
            })
    void forwardsCollectionAndSubpath(String service) throws Exception {
        var bearer = "Bearer " + jwt(ISSUER, "river-api");
        for (String suffix : List.of("", "/one?limit=3")) {
            String path = "/api/" + service + suffix;
            var result = send(request(path).header("Authorization", bearer));
            assertEquals(200, result.statusCode());
            assertEquals(service + " " + path, result.body());
        }
    }

    @Test
    void acceptsForwardedIpOnlyFromConfiguredProxy() {
        var resolver = new GatewayApplication().clientIpRateLimitKey(List.of("192.0.2.10"));
        var proxied = MockServerHttpRequest.post("/api/auth/login")
                .remoteAddress(new InetSocketAddress("192.0.2.10", 12345))
                .header("X-Forwarded-For", "203.0.113.42")
                .build();
        var direct = MockServerHttpRequest.post("/api/auth/login")
                .remoteAddress(new InetSocketAddress("192.0.2.20", 12345))
                .header("X-Forwarded-For", "203.0.113.42")
                .build();

        assertEquals(
                "ip:203.0.113.42",
                resolver.resolve(MockServerWebExchange.from(proxied)).block());
        assertEquals(
                "ip:192.0.2.20",
                resolver.resolve(MockServerWebExchange.from(direct)).block());
    }

    @Test
    void preservesPaymentRequestAndUpstreamStatus() throws Exception {
        String bearer = "Bearer " + jwt(ISSUER, "river-api");
        String body = "{\"amount\":500}";
        var result = send(request("/api/payments")
                .header("Authorization", bearer)
                .header("Idempotency-Key", "req-42")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)));
        assertEquals(202, result.statusCode());
        assertEquals(String.join("\n", "payments", "/api/payments", bearer, "req-42", body), result.body());
    }

    @Test
    void allowsPublicAuthRequests() throws Exception {
        for (String path : List.of("/api/auth/login", "/api/auth/register", "/api/auth/password-reset")) {
            var result = send(request(path)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}")));
            assertEquals(202, result.statusCode());
            assertTrue(result.body().startsWith("auth\n" + path));
        }
    }

    @Test
    void forwardsAdminUsersAndLegacyPathsToAuth() throws Exception {
        String bearer = "Bearer " + jwt(ISSUER, "river-api");
        for (String base : List.of("/api/admin/users", "/api/auth/users")) {
            assertEquals(401, send(request(base)).statusCode());
            for (String suffix : List.of("?first=1&max=3", "/user-1")) {
                var result = send(request(base + suffix).header("Authorization", bearer));
                assertEquals(200, result.statusCode());
                assertEquals("auth /api/admin/users" + suffix, result.body());
            }
        }
    }

    @Test
    void exposesProfileOnlyUnderCustomers() throws Exception {
        String bearer = "Bearer " + jwt(ISSUER, "river-api");
        var profile = send(request("/api/customers/me").header("Authorization", bearer));
        assertEquals(200, profile.statusCode());
        assertEquals("customers /api/customers/me", profile.body());
        assertEquals(
                404,
                send(request("/api/users/me").header("Authorization", bearer)).statusCode());
    }

    @Test
    void checksIssuerAndAudienceAndExposesHealth() throws Exception {
        assertEquals(200, send(request("/health")).statusCode());
        assertEquals(401, send(request("/api/payments")).statusCode());
        for (String invalid : List.of(jwt(ISSUER, "another-api"), jwt("http://another-issuer", "river-api"))) {
            assertEquals(
                    401,
                    send(request("/api/payments").header("Authorization", "Bearer " + invalid))
                            .statusCode());
        }
        assertEquals(
                404,
                send(request("/api/users-extra").header("Authorization", "Bearer " + jwt(ISSUER, "river-api")))
                        .statusCode());
    }

    @Test
    void handlesCorsPreflightBeforeAuthentication() throws Exception {
        String origin = "http://localhost:5173";
        var response = send(preflight(origin));

        assertEquals(200, response.statusCode());
        assertEquals(
                origin,
                response.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
        assertEquals(403, send(preflight("https://other.example")).statusCode());
    }

    private HttpRequest.Builder preflight(String origin) {
        return request("/api/payments")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Authorization, Content-Type, Idempotency-Key")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody());
    }

    @Test
    void rateLimitsPublicAuthByClientIp() throws Exception {
        when(limiter.isAllowed(eq("public-auth"), startsWith("ip:")))
                .thenReturn(Mono.just(new RateLimiter.Response(false, Map.of("X-RateLimit-Remaining", "0"))));

        var response = send(request("/api/auth/login").POST(HttpRequest.BodyPublishers.ofString("{}")));

        assertEquals(429, response.statusCode());
        assertEquals("0", response.headers().firstValue("X-RateLimit-Remaining").orElseThrow());
    }

    @Test
    void rateLimitsBankingRoutesBySubject() throws Exception {
        String bearer = "Bearer " + jwt(ISSUER, "river-api");
        var response = send(request("/api/accounts").header("Authorization", bearer));

        assertEquals(200, response.statusCode());
        verify(limiter).isAllowed("accounts", "subject:anna");
    }

    @Test
    void exposesSwaggerUiAndRoutesServiceDocumentsWithoutJwt() throws Exception {
        assertEquals(200, send(request("/swagger-ui/index.html")).statusCode());
        var config = send(request("/v3/api-docs/swagger-config"));
        assertEquals(200, config.statusCode());
        assertTrue(config.body().contains("/v3/api-docs/accounts"));
        for (String alias : List.of("customers", "users")) {
            var profileDocs = send(request("/v3/api-docs/" + alias));
            assertEquals(200, profileDocs.statusCode());
            assertEquals("customers /v3/api-docs", profileDocs.body());
        }
        var response = send(request("/v3/api-docs/accounts"));
        assertEquals(200, response.statusCode());
        assertEquals("accounts /v3/api-docs", response.body());
    }
}
