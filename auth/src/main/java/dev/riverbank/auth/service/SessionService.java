package dev.riverbank.auth.service;

import dev.riverbank.auth.dto.SessionResponse;
import java.util.Collection;
import java.util.List;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class SessionService {
    public SessionResponse currentSession(JwtAuthenticationToken user) {
        var jwt = user.getToken();
        var realm = jwt.getClaimAsMap("realm_access");
        List<String> roles = realm != null && realm.get("roles") instanceof Collection<?> names
                ? names.stream().map(String::valueOf).sorted().toList()
                : List.of();
        return new SessionResponse(
                user.getName(), jwt.getClaimAsString("preferred_username"), jwt.getClaimAsString("email"), roles);
    }
}
