package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@JsonPropertyOrder({
        "totalMatches", "wins", "draws", "losses",
        "winRate", "drawRate", "lossRate",
        "goalsScored", "goalsConceded", "goalDifference"
})
public class TeamStatisticsResponse {

    private int totalMatches;
    private int wins;
    private int draws;
    private int losses;
    private BigDecimal winRate;
    private BigDecimal drawRate;
    private BigDecimal lossRate;
    private int goalsScored;
    private int goalsConceded;
    private int goalDifference;
}
