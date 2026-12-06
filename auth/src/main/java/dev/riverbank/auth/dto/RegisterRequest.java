package dev.riverbank.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 64)
        @Pattern(regexp = "[A-Za-z0-9._-]+",
                message = "Логин может содержать только латинские буквы, цифры, точку, дефис и подчёркивание")
        String username,
        @NotBlank
        @Email
        @Size(max = 254)
        String email,
        @NotBlank
        @Size(min = 8, max = 128)
        String password,
        @NotBlank
        @Size(max = 64)
        String firstName,
        @NotBlank
        @Size(max = 64)
        String lastName) {
}
