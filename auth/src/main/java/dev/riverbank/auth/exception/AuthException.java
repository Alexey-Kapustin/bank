package dev.riverbank.auth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

public final class AuthException extends ResponseStatusException {
    private AuthException(HttpStatus status, String message) {
        super(status, message);
    }

    public static AuthException invalidAuthorizationCode() {
        return new AuthException(HttpStatus.BAD_REQUEST, "Keycloak отклонил код авторизации");
    }

    public static AuthException tokenExchangeUnavailable() {
        return new AuthException(HttpStatus.BAD_GATEWAY, "Не удалось получить токены Keycloak");
    }

    public static AuthException registrationFailure(HttpStatusCode upstreamStatus) {
        if (upstreamStatus.isSameCodeAs(HttpStatus.CONFLICT)) {
            return new AuthException(HttpStatus.CONFLICT, "Имя пользователя или email уже заняты");
        }
        if (upstreamStatus.isSameCodeAs(HttpStatus.BAD_REQUEST)) {
            return new AuthException(HttpStatus.BAD_REQUEST, "Данные регистрации отклонены");
        }
        return registrationUnavailable();
    }

    public static AuthException registrationUnavailable() {
        return new AuthException(HttpStatus.BAD_GATEWAY, "Не удалось завершить регистрацию в Keycloak");
    }
}
