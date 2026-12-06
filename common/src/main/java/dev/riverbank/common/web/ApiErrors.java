package dev.riverbank.common.web;

import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

/** One predictable JSON shape for every validation failure. */
@RestControllerAdvice
public class ApiErrors {
    public record FieldProblem(String field, String message) {}

    public record ApiError(String error, List<FieldProblem> fields) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidBody(MethodArgumentNotValidException exception) {
        List<FieldProblem> problems = new ArrayList<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            problems.add(new FieldProblem(error.getField(), error.getDefaultMessage()));
        }
        for (var error : exception.getBindingResult().getGlobalErrors()) {
            problems.add(new FieldProblem(error.getObjectName(), error.getDefaultMessage()));
        }
        return new ApiError("Ошибка валидации", problems);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidMethodArgument(HandlerMethodValidationException exception) {
        List<FieldProblem> problems = new ArrayList<>();
        exception.getAllValidationResults().forEach(result ->
                result.getResolvableErrors().forEach(error ->
                        problems.add(new FieldProblem(result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage()))));
        return new ApiError("Ошибка валидации", problems);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidParameter(ConstraintViolationException exception) {
        List<FieldProblem> problems = exception.getConstraintViolations().stream()
                .map(violation -> new FieldProblem(
                        violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();
        return new ApiError("Ошибка валидации", problems);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError unreadableBody(HttpMessageNotReadableException exception) {
        return new ApiError("Некорректный JSON запроса", List.of());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingRequestHeaderException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidRequest(Exception exception) {
        return new ApiError("Некорректный параметр запроса", List.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> businessRule(ResponseStatusException exception) {
        String message = exception.getReason() == null ? "Запрос отклонён" : exception.getReason();
        return ResponseEntity.status(exception.getStatusCode()).body(new ApiError(message, List.of()));
    }
}
