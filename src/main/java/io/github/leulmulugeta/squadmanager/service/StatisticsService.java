package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.PlayerStatisticsResponse;
import io.github.leulmulugeta.squadmanager.dto.TeamStatisticsResponse;
import io.github.leulmulugeta.squadmanager.exception.PlayerNotFoundException;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.MatchParticipant;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import io.github.leulmulugeta.squadmanager.model.enums.ParticipationRole;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final int DECIMAL_SCALE = 2;

    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final MatchParticipantRepository matchParticipantRepository;

    private static BigDecimal calculatePercentage(int count, int total) {
        if (total == 0) {
            return null;
        }
        return BigDecimal.valueOf(count)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(total), DECIMAL_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal calculateAverage(int sum, int count) {
        if (count == 0) {
            return null;
        }
        return BigDecimal.valueOf(sum)
                .divide(BigDecimal.valueOf(count), DECIMAL_SCALE, RoundingMode.HALF_UP);
    }

    private static PlayerPosition findBestRatedPosition(Map<PlayerPosition, RatingAccumulator> ratingsByPosition) {
        PlayerPosition bestPosition = null;
        RatingAccumulator bestStats = null;

        for (Map.Entry<PlayerPosition, RatingAccumulator> entry : ratingsByPosition.entrySet()) {
            PlayerPosition position = entry.getKey();
            RatingAccumulator stats = entry.getValue();

            if (bestStats == null || isBetterPosition(stats, bestStats)) {
                bestPosition = position;
                bestStats = stats;
            }
        }

        return bestPosition;
    }

    private static boolean isBetterPosition(RatingAccumulator candidate, RatingAccumulator currentBest) {
        // Cross-multiplication compares exact averages (sum / count) without floating-point rounding error
        long candidateWeightedSum = (long) candidate.sum * currentBest.count;
        long currentBestWeightedSum = (long) currentBest.sum * candidate.count;

        if (candidateWeightedSum != currentBestWeightedSum) {
            return candidateWeightedSum > currentBestWeightedSum;
        }
        return candidate.count > currentBest.count;
    }

    private static int calculateCurrentSelectionStreak(List<Match> orderedPlayedMatches,
                                                       Set<Integer> participatedMatchIds) {
        int streak = 0;
        for (int i = orderedPlayedMatches.size() - 1; i >= 0; i--) {
            if (participatedMatchIds.contains(orderedPlayedMatches.get(i).getMatchId())) {
                streak++;
            } else {
                break;
            }
        }
        return streak;
    }

    private static PlayerStatisticsResponse computePlayerStatistics(Player player,
                                                                    List<MatchParticipant> playedParticipations,
                                                                    List<Match> orderedPlayedMatches) {
        int starts = 0;
        int substitutions = 0;
        int matchesWon = 0;
        int ratingSum = 0;
        int ratedCount = 0;
        Map<PlayerPosition, RatingAccumulator> ratingsByPosition = new EnumMap<>(PlayerPosition.class);
        Set<Integer> participatedMatchIds = new HashSet<>();

        for (MatchParticipant participant : playedParticipations) {
            Match match = participant.getMatch();
            participatedMatchIds.add(match.getMatchId());

            if (participant.getRole() == ParticipationRole.STARTER) {
                starts++;
            } else {
                substitutions++;
            }

            if (match.getTeamScore() > match.getOpponentScore()) {
                matchesWon++;
            }

            Integer rating = participant.getRating();
            if (rating != null) {
                ratingSum += rating;
                ratedCount++;
                ratingsByPosition
                        .computeIfAbsent(participant.getPosition(), ignored -> new RatingAccumulator())
                        .add(rating);
            }
        }

        int totalParticipations = starts + substitutions;

        return PlayerStatisticsResponse.builder()
                .playerId(player.getPlayerId())
                .firstName(player.getFirstName())
                .lastName(player.getLastName())
                .status(player.getStatus())
                .position(player.getPosition())
                .starts(starts)
                .substitutions(substitutions)
                .totalParticipations(totalParticipations)
                .matchesWon(matchesWon)
                .winRate(calculatePercentage(matchesWon, totalParticipations))
                .averageRating(calculateAverage(ratingSum, ratedCount))
                .bestRatedPosition(findBestRatedPosition(ratingsByPosition))
                .currentSelectionStreak(calculateCurrentSelectionStreak(orderedPlayedMatches, participatedMatchIds))
                .build();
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

    public List<PlayerStatisticsResponse> getAllPlayersStatistics() {
        List<Player> players = playerRepository.findAllByDeletedFalseOrderByPlayerIdAsc();
        if (players.isEmpty()) {
            return List.of();
        }

        List<Match> orderedPlayedMatches = matchRepository.findAllByStatusOrderByKickoffAtAscMatchIdAsc(MatchStatus.PLAYED);
        List<MatchParticipant> playedParticipations =
                matchParticipantRepository.findAllByMatch_StatusAndPlayer_DeletedFalse(MatchStatus.PLAYED);

        Map<Integer, List<MatchParticipant>> participationsByPlayerId = playedParticipations.stream()
                .collect(Collectors.groupingBy(p -> p.getPlayer().getPlayerId()));

        return players.stream()
                .map(player -> computePlayerStatistics(
                        player,
                        participationsByPlayerId.getOrDefault(player.getPlayerId(), List.of()),
                        orderedPlayedMatches
                ))
                .toList();
    }

    public PlayerStatisticsResponse getPlayerStatistics(Integer playerId) {
        Player player = playerRepository.findByPlayerIdAndDeletedFalse(playerId)
                .orElseThrow(PlayerNotFoundException::new);

        List<Match> orderedPlayedMatches = matchRepository.findAllByStatusOrderByKickoffAtAscMatchIdAsc(MatchStatus.PLAYED);
        List<MatchParticipant> playedParticipations =
                matchParticipantRepository.findAllByMatch_StatusAndPlayer_PlayerId(MatchStatus.PLAYED, playerId);

        return computePlayerStatistics(player, playedParticipations, orderedPlayedMatches);
    }

    private static final class RatingAccumulator {
        private int sum;
        private int count;

        private void add(int rating) {
            sum += rating;
            count++;
        }
    }
}
