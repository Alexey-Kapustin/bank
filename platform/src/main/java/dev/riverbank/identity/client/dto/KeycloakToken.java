package dev.riverbank.identity.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakToken(@JsonProperty("access_token") String accessToken,
                            @JsonProperty("expires_in") long expiresIn,
                            @JsonProperty("refresh_token") String refreshToken,
                            @JsonProperty("refresh_expires_in") long refreshExpiresIn,
                            @JsonProperty("token_type") String tokenType,
                            @JsonProperty("id_token") String idToken) {
}
