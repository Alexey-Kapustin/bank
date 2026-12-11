package dev.riverbank.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 2048) String code,

        @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}")
        String codeVerifier,

        @NotBlank @Size(max = 2048) String redirectUri) {}
