package dev.riverbank.users.controller;

import dev.riverbank.users.dto.ProfileResponse;
import dev.riverbank.users.dto.ProfileUpdateRequest;
import dev.riverbank.users.service.UserProfileService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UsersController {
    private final UserProfileService service;

    @GetMapping
    public ProfileResponse me(JwtAuthenticationToken user) {
        return service.me(user.getName(), user.getToken().getClaimAsString("preferred_username"));
    }

    @PutMapping
    public void edit(Principal user, @Valid @RequestBody ProfileUpdateRequest profile) {
        service.edit(user.getName(), profile);
    }
}
