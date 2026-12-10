package dev.riverbank.customers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank(message = "Введите имя")
        @Size(max = 100, message = "Введите имя до 100 символов")
        String displayName,

        @NotNull(message = "Введите контакт")
        @Size(max = 150, message = "Слишком длинный контакт")
        String contact) {
}
