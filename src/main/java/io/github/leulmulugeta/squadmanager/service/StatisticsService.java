package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.TeamStatisticsResponse;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final int DECIMAL_SCALE = 2;

    private final MatchRepository matchRepository;

    private static BigDecimal calculatePercentage(int count, int total) {
        if (total == 0) {
            return null;
        }
        return BigDecimal.valueOf(count)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(total), DECIMAL_SCALE, RoundingMode.HALF_UP);
    }

    public TeamStatisticsResponse getTeamStatistics() {
        List<Match> playedMatches = matchRepository.findAllByStatus(MatchStatus.PLAYED);

        int totalMatches = playedMatches.size();
        int wins = 0;
        int draws = 0;
        int losses = 0;
        int goalsScored = 0;
        int goalsConceded = 0;

        for (Match match : playedMatches) {
            int teamScore = match.getTeamScore();
            int opponentScore = match.getOpponentScore();

            goalsScored += teamScore;
            goalsConceded += opponentScore;

            if (teamScore > opponentScore) {
                wins++;
            } else if (teamScore == opponentScore) {
                draws++;
            } else {
                losses++;
            }
        }

        return TeamStatisticsResponse.builder()
                .totalMatches(totalMatches)
                .wins(wins)
                .draws(draws)
                .losses(losses)
                .winRate(calculatePercentage(wins, totalMatches))
                .drawRate(calculatePercentage(draws, totalMatches))
                .lossRate(calculatePercentage(losses, totalMatches))
                .goalsScored(goalsScored)
                .goalsConceded(goalsConceded)
                .goalDifference(goalsScored - goalsConceded)
                .build();
    }
}
