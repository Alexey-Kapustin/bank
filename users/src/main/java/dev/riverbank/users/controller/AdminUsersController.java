package dev.riverbank.users.controller;

import dev.riverbank.users.dto.RoleUpdateRequest;
import dev.riverbank.users.dto.UserDetails;
import dev.riverbank.users.dto.UserSummary;
import dev.riverbank.users.service.AdminUsersService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('admin')")
public class AdminUsersController {
    private final AdminUsersService service;

    @GetMapping
    public List<UserSummary> list(@RequestParam(required = false) String search,
                                  @RequestParam(defaultValue = "0") @Min(0) int first,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int max) {
        return service.listUsers(search, first, max);
    }

    @GetMapping("/{id}")
    public UserDetails user(@PathVariable String id) {
        return service.user(id);
    }

    @PutMapping("/{id}/roles")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void roles(@PathVariable String id, @Valid @RequestBody RoleUpdateRequest request,
                      JwtAuthenticationToken actor) {
        service.replaceRoles(id, request.roles(), actor.getName());
    }
}
