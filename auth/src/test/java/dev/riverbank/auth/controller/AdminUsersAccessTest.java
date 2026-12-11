package dev.riverbank.auth.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.riverbank.auth.service.AdminUsersService;
import dev.riverbank.platform.BankConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminUsersController.class)
@ContextConfiguration(classes = {AdminUsersController.class, BankConfiguration.class})
class AdminUsersAccessTest {
    private static final String ROLE_PATH = "/api/admin/users/target-user/roles";
    private static final String ROLE_REQUEST = "{\"roles\":[\"analyst\"]}";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private JwtDecoder decoder;

    @MockBean
    private AdminUsersService service;

    @Test
    void protectedRoleUpdateAcceptsOnlyAnAdmin() throws Exception {
        when(decoder.decode("analyst-token")).thenReturn(token("analyst-token", "analyst-user", "analyst"));
        when(decoder.decode("admin-token")).thenReturn(token("admin-token", "admin-user", "admin"));

        mvc.perform(put(ROLE_PATH).contentType(MediaType.APPLICATION_JSON).content(ROLE_REQUEST))
                .andExpect(status().isUnauthorized());
        mvc.perform(put(ROLE_PATH)
                        .header("Authorization", "Bearer analyst-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ROLE_REQUEST))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);

        mvc.perform(put(ROLE_PATH)
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ROLE_REQUEST))
                .andExpect(status().isNoContent());
        verify(service).replaceRoles("target-user", List.of("analyst"), "admin-user");
    }

    private Jwt token(String value, String subject, String role) {
        return Jwt.withTokenValue(value)
                .header("alg", "RS256")
                .subject(subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();
    }
}
