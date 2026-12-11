package dev.riverbank.auth.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import dev.riverbank.identity.config.KeycloakProperties;
import java.time.Duration;
import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class ResetThrottleTest {
    private static final KeycloakProperties KEYCLOAK =
            new KeycloakProperties("http://keycloak", "river", "river-auth", "secret");

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> values;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void usesSharedKeysWithTtlAndSeparateIdentityAndUserScopes() {
        var keys = new HashSet<String>();
        when(values.setIfAbsent(anyString(), eq("1"), eq(Duration.ofMinutes(1))))
                .thenAnswer(invocation -> {
                    String key = invocation.getArgument(0);
                    assertFalse(key.contains("anna@example.test"));
                    return keys.add(key);
                });
        var first = new ResetThrottle(redis, KEYCLOAK);
        var second = new ResetThrottle(redis, KEYCLOAK);

        assertTrue(first.allowIdentity("Anna@example.test"));
        assertFalse(second.allowIdentity("anna@example.test"));
        assertTrue(second.allowUser("anna@example.test"));
        assertFalse(first.allowUser("anna@example.test"));
    }

    @Test
    void refusesToSendWhenRedisIsUnavailable() {
        when(values.setIfAbsent(anyString(), eq("1"), eq(Duration.ofMinutes(1))))
                .thenThrow(new RedisConnectionFailureException("Redis unavailable"));

        assertFalse(new ResetThrottle(redis, KEYCLOAK).allowIdentity("anna"));
    }
}
