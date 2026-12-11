package dev.riverbank.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginTest {
    private static final String VERIFIER = "a".repeat(43);
    private static HttpServer keycloak;

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void keycloak(DynamicPropertyRegistry properties) throws IOException {
        keycloak = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        keycloak.createContext("/realms/river/protocol/openid-connect/token", exchange -> {
            try (exchange) {
                String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                assertEquals("POST", exchange.getRequestMethod());
                assertTrue(exchange.getRequestHeaders()
                        .getFirst("Content-Type")
                        .startsWith("application/x-www-form-urlencoded"));
                assertNull(exchange.getRequestHeaders().getFirst("Authorization"));
                boolean valid = Set.of(form.split("&"))
                        .equals(Set.of(
                                "grant_type=authorization_code",
                                "client_id=river-cli",
                                "code=valid",
                                "code_verifier=" + VERIFIER,
                                "redirect_uri=http%3A%2F%2Flocalhost%3A8080%2F"));
                String body = valid ? """
                          {"access_token":"access","expires_in":300,"refresh_token":"refresh",
                           "refresh_expires_in":1800,"token_type":"Bearer","id_token":"identity","scope":"openid"}
                          """ : """
                          {"error":"invalid_grant","error_description":"Internal Keycloak detail"}
                          """;
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(valid ? 200 : 400, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        keycloak.start();
        properties.add(
                "keycloak.url",
                () -> "http://127.0.0.1:" + keycloak.getAddress().getPort());
    }

    @AfterAll
    static void stopKeycloak() {
        if (keycloak != null) {
            keycloak.stop(0);
        }
    }

    @Test
    void exchangesCodeWithoutBearerAndDoesNotCacheTokens() throws Exception {
        var response = login("valid", VERIFIER);

        assertEquals(200, response.statusCode());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        assertTrue(response.body().contains("\"accessToken\":\"access\""));
        assertTrue(response.body().contains("\"refreshToken\":\"refresh\""));
    }

    @Test
    void rejectsInvalidGrantWithoutExposingKeycloakDetails() throws Exception {
        var response = login("expired", VERIFIER);

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Keycloak отклонил код авторизации"));
        assertFalse(response.body().contains("Internal Keycloak detail"));
    }

    @Test
    void rejectsInvalidVerifier() throws Exception {
        var response = login("valid", "short");

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("\"field\":\"codeVerifier\""));
    }

    @Test
    void exposesOpenApiWithBearerAuthentication() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/v3/api-docs"))
                .build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"/api/auth/login\""));
        assertTrue(response.body().contains("\"security\":[]"));
        assertTrue(response.body().contains("\"bearerAuth\""));
    }

    private HttpResponse<String> login(String code, String verifier) throws IOException, InterruptedException {
        String body = """
                {"code":"%s","codeVerifier":"%s","redirectUri":"http://localhost:8080/"}
                """.formatted(code, verifier);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
