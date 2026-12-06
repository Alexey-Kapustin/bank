package dev.riverbank.auth.dto;

public record UserSummary(String id, String username, String email, boolean enabled) {
}
