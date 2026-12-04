package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.github.leulmulugeta.squadmanager.model.enums.MatchLocation;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@JsonPropertyOrder({
        "matchId", "kickoffAt", "location", "address",
        "opponentName", "teamScore", "opponentScore"
})
public class MatchResponse {

    private Integer matchId;
    private LocalDateTime kickoffAt;
    private MatchLocation location;
    private String address;
    private String opponentName;
    private Integer teamScore;
    private Integer opponentScore;
}
