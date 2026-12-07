package dev.riverbank.users.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RoleUpdateRequest(@NotNull List<@NotBlank String> roles) {
}
