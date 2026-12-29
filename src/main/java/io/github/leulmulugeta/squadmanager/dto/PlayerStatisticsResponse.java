package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@JsonPropertyOrder({
        "playerId", "firstName", "lastName", "status", "position",
        "starts", "substitutions", "totalParticipations",
        "matchesWon", "winRate", "averageRating",
        "bestRatedPosition", "currentSelectionStreak"
})
public class PlayerStatisticsResponse {

    private Integer playerId;
    private String firstName;
    private String lastName;
    private PlayerStatus status;
    private PlayerPosition position;
    private int starts;
    private int substitutions;
    private int totalParticipations;
    private int matchesWon;
    private BigDecimal winRate;
    private BigDecimal averageRating;
    private PlayerPosition bestRatedPosition;
    private int currentSelectionStreak;
}
