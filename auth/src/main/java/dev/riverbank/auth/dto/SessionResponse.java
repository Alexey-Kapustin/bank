package dev.riverbank.auth.dto;

import java.util.List;

public record SessionResponse(String subject, String username, String email, List<String> roles) {
}
