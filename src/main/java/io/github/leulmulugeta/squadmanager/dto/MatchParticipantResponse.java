package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.github.leulmulugeta.squadmanager.model.enums.ParticipationRole;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonPropertyOrder({
        "playerId", "firstName", "lastName", "playerStatus",
        "role", "position", "rating"
})
public class MatchParticipantResponse {

    private Integer playerId;
    private String firstName;
    private String lastName;
    private PlayerStatus playerStatus;
    private ParticipationRole role;
    private PlayerPosition position;
    private Integer rating;
}
