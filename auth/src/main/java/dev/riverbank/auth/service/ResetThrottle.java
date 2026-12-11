package dev.riverbank.auth.service;

import static java.nio.charset.StandardCharsets.UTF_8;

import dev.riverbank.identity.config.KeycloakProperties;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResetThrottle {
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final StringRedisTemplate redis;
    private final KeycloakProperties properties;

    public boolean allowIdentity(String identity) {
        return acquire("identity", identity.toLowerCase(Locale.ROOT));
    }

    public boolean allowUser(String userId) {
        return acquire("user", userId);
    }

    private boolean acquire(String type, String value) {
        String key = "auth:password-reset:" + properties.realm() + ":" + type + ":" + digest(value);
        try {
            return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, "1", WINDOW));
        } catch (DataAccessException exception) {
            log.warn(
                    "Сброс пароля пропущен из-за ошибки Redis, тип={}",
                    exception.getClass().getSimpleName());
            return false;
        }
    }

    private static String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
