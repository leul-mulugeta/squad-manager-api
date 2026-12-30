package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.github.leulmulugeta.squadmanager.model.enums.UserRole;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonPropertyOrder({"token", "type", "email", "role", "playerId"})
public class JwtResponse {

    private final String token;

    @Builder.Default
    private final String type = "Bearer";

    private final String email;
    private final UserRole role;
    private final Integer playerId;
}
