package dev.riverbank.auth.dto;

import java.util.List;

public record UserDetails(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        boolean enabled,
        List<String> roles) {}
