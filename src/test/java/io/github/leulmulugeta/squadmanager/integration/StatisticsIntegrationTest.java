package io.github.leulmulugeta.squadmanager.integration;

import io.github.leulmulugeta.squadmanager.MySqlTestConfiguration;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.MatchParticipant;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.*;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerCommentRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@WithMockUser(roles = "COACH")
class StatisticsIntegrationTest {

    private static final String TEAM_STATISTICS_ENDPOINT = "/statistics/team";
    private static final String PLAYERS_STATISTICS_ENDPOINT = "/statistics/players";
    private static final String PLAYER_STATISTICS_ENDPOINT = "/statistics/players/{playerId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchParticipantRepository matchParticipantRepository;

    @Autowired
    private PlayerCommentRepository playerCommentRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private PlayerRepository playerRepository;

    private int nextLicenseNumber;

    @BeforeEach
    void clearDatabase() {
        matchParticipantRepository.deleteAll();
        playerCommentRepository.deleteAll();
        matchRepository.deleteAll();
        playerRepository.deleteAll();
        nextLicenseNumber = 1000;
    }

    @Test
    void getTeamStatistics_shouldReturnZeroCountsAndNullRatesWhenDatabaseIsEmpty() throws Exception {
        mockMvc.perform(get(TEAM_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalMatches").value(0))
                .andExpect(jsonPath("$.wins").value(0))
                .andExpect(jsonPath("$.draws").value(0))
                .andExpect(jsonPath("$.losses").value(0))
                .andExpect(jsonPath("$.winRate").value(nullValue()))
                .andExpect(jsonPath("$.drawRate").value(nullValue()))
                .andExpect(jsonPath("$.lossRate").value(nullValue()))
                .andExpect(jsonPath("$.goalsScored").value(0))
                .andExpect(jsonPath("$.goalsConceded").value(0))
                .andExpect(jsonPath("$.goalDifference").value(0));
    }

    @Test
    void getTeamStatistics_shouldIgnoreScheduledAndCancelledMatches() throws Exception {
        saveMatch(LocalDateTime.of(2026, 4, 1, 15, 0), MatchStatus.SCHEDULED, null, null);
        saveMatch(LocalDateTime.of(2026, 4, 5, 15, 0), MatchStatus.CANCELLED, null, null);

        mockMvc.perform(get(TEAM_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalMatches").value(0))
                .andExpect(jsonPath("$.wins").value(0))
                .andExpect(jsonPath("$.draws").value(0))
                .andExpect(jsonPath("$.losses").value(0))
                .andExpect(jsonPath("$.winRate").value(nullValue()))
                .andExpect(jsonPath("$.drawRate").value(nullValue()))
                .andExpect(jsonPath("$.lossRate").value(nullValue()))
                .andExpect(jsonPath("$.goalsScored").value(0))
                .andExpect(jsonPath("$.goalsConceded").value(0))
                .andExpect(jsonPath("$.goalDifference").value(0));
    }

    @Test
    void getTeamStatistics_shouldComputeStatsWithHalfUpRoundingAndPositiveGoalDifference() throws Exception {
        // 3 wins, 1 draw, 2 losses => 6 played matches (50.00%, 16.67%, 33.33%)
        saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 3, 1);
        saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 2, 0);
        saveMatch(LocalDateTime.of(2026, 3, 15, 15, 0), MatchStatus.PLAYED, 4, 2);
        saveMatch(LocalDateTime.of(2026, 3, 22, 15, 0), MatchStatus.PLAYED, 1, 1);
        saveMatch(LocalDateTime.of(2026, 3, 29, 15, 0), MatchStatus.PLAYED, 0, 1);
        saveMatch(LocalDateTime.of(2026, 4, 5, 15, 0), MatchStatus.PLAYED, 1, 2);
        // Non-played matches must be ignored
        saveMatch(LocalDateTime.of(2026, 4, 12, 15, 0), MatchStatus.SCHEDULED, null, null);
        saveMatch(LocalDateTime.of(2026, 4, 19, 15, 0), MatchStatus.CANCELLED, null, null);

        mockMvc.perform(get(TEAM_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalMatches").value(6))
                .andExpect(jsonPath("$.wins").value(3))
                .andExpect(jsonPath("$.draws").value(1))
                .andExpect(jsonPath("$.losses").value(2))
                .andExpect(jsonPath("$.winRate").value(50.0))
                .andExpect(jsonPath("$.drawRate").value(16.67))
                .andExpect(jsonPath("$.lossRate").value(33.33))
                .andExpect(jsonPath("$.goalsScored").value(11))
                .andExpect(jsonPath("$.goalsConceded").value(7))
                .andExpect(jsonPath("$.goalDifference").value(4));
    }

    @Test
    void getTeamStatistics_shouldReturnNegativeGoalDifferenceWhenConcedingMoreGoals() throws Exception {
        saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 0, 3);
        saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 1, 2);

        mockMvc.perform(get(TEAM_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalMatches").value(2))
                .andExpect(jsonPath("$.wins").value(0))
                .andExpect(jsonPath("$.draws").value(0))
                .andExpect(jsonPath("$.losses").value(2))
                .andExpect(jsonPath("$.winRate").value(0.0))
                .andExpect(jsonPath("$.drawRate").value(0.0))
                .andExpect(jsonPath("$.lossRate").value(100.0))
                .andExpect(jsonPath("$.goalsScored").value(1))
                .andExpect(jsonPath("$.goalsConceded").value(5))
                .andExpect(jsonPath("$.goalDifference").value(-4));
    }

    @Test
    void getTeamStatistics_shouldIncludePlayedMatchEvenWhenParticipantsAreDeleted() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 2, 1);
        Player deletedPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.FORWARD, true);
        saveParticipant(playedMatch, deletedPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 4);

        mockMvc.perform(get(TEAM_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalMatches").value(1))
                .andExpect(jsonPath("$.wins").value(1))
                .andExpect(jsonPath("$.draws").value(0))
                .andExpect(jsonPath("$.losses").value(0))
                .andExpect(jsonPath("$.winRate").value(100.0))
                .andExpect(jsonPath("$.drawRate").value(0.0))
                .andExpect(jsonPath("$.lossRate").value(0.0))
                .andExpect(jsonPath("$.goalsScored").value(2))
                .andExpect(jsonPath("$.goalsConceded").value(1))
                .andExpect(jsonPath("$.goalDifference").value(1));
    }

    @Test
    void getAllPlayersStatistics_shouldReturnEmptyListWhenNoActivePlayers() throws Exception {
        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void getAllPlayersStatistics_shouldExcludeDeletedPlayersAndOrderByPlayerId() throws Exception {
        Player firstPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.GOALKEEPER, false);
        Player deletedPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.FORWARD, true);
        Player secondPlayer = savePlayer(PlayerStatus.INJURED, PlayerPosition.DEFENDER, false);

        Match playedMatch = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 2, 0);
        saveParticipant(playedMatch, deletedPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 5);

        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].playerId").value(firstPlayer.getPlayerId()))
                .andExpect(jsonPath("$[0].firstName").value(firstPlayer.getFirstName()))
                .andExpect(jsonPath("$[0].lastName").value(firstPlayer.getLastName()))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].position").value("GOALKEEPER"))
                .andExpect(jsonPath("$[1].playerId").value(secondPlayer.getPlayerId()))
                .andExpect(jsonPath("$[1].firstName").value(secondPlayer.getFirstName()))
                .andExpect(jsonPath("$[1].lastName").value(secondPlayer.getLastName()))
                .andExpect(jsonPath("$[1].status").value("INJURED"))
                .andExpect(jsonPath("$[1].position").value("DEFENDER"));
    }

    @Test
    void getAllPlayersStatistics_shouldReturnZeroCountsAndNullMetricsWhenPlayerHasNoPlayedMatches() throws Exception {
        Player player = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.MIDFIELDER, false);
        Match scheduledMatch = saveMatch(LocalDateTime.of(2026, 4, 1, 15, 0), MatchStatus.SCHEDULED, null, null);
        Match cancelledMatch = saveMatch(LocalDateTime.of(2026, 4, 8, 15, 0), MatchStatus.CANCELLED, null, null);

        saveParticipant(scheduledMatch, player, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, null);
        saveParticipant(cancelledMatch, player, ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD, null);

        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].playerId").value(player.getPlayerId()))
                .andExpect(jsonPath("$[0].starts").value(0))
                .andExpect(jsonPath("$[0].substitutions").value(0))
                .andExpect(jsonPath("$[0].totalParticipations").value(0))
                .andExpect(jsonPath("$[0].matchesWon").value(0))
                .andExpect(jsonPath("$[0].winRate").value(nullValue()))
                .andExpect(jsonPath("$[0].averageRating").value(nullValue()))
                .andExpect(jsonPath("$[0].bestRatedPosition").value(nullValue()))
                .andExpect(jsonPath("$[0].currentSelectionStreak").value(0));
    }

    @Test
    void getAllPlayersStatistics_shouldComputeStatsAndHandleUnratedParticipations() throws Exception {
        Player ratedPlayer = savePlayer(PlayerStatus.INJURED, PlayerPosition.DEFENDER, false);
        Player unratedPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.GOALKEEPER, false);

        Match win1 = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 2, 0);
        Match draw = saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 1, 1);
        Match win2 = saveMatch(LocalDateTime.of(2026, 3, 15, 15, 0), MatchStatus.PLAYED, 3, 1);

        saveParticipant(win1, ratedPlayer, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, 5);
        saveParticipant(draw, ratedPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, null);
        saveParticipant(win2, ratedPlayer, ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD, 4);

        saveParticipant(win1, unratedPlayer, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);
        saveParticipant(draw, unratedPlayer, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);

        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].playerId").value(ratedPlayer.getPlayerId()))
                .andExpect(jsonPath("$[0].status").value("INJURED"))
                .andExpect(jsonPath("$[0].position").value("DEFENDER"))
                .andExpect(jsonPath("$[0].starts").value(2))
                .andExpect(jsonPath("$[0].substitutions").value(1))
                .andExpect(jsonPath("$[0].totalParticipations").value(3))
                .andExpect(jsonPath("$[0].matchesWon").value(2))
                .andExpect(jsonPath("$[0].winRate").value(66.67))
                .andExpect(jsonPath("$[0].averageRating").value(4.5))
                .andExpect(jsonPath("$[0].bestRatedPosition").value("MIDFIELDER"))
                .andExpect(jsonPath("$[0].currentSelectionStreak").value(3))
                .andExpect(jsonPath("$[1].playerId").value(unratedPlayer.getPlayerId()))
                .andExpect(jsonPath("$[1].starts").value(2))
                .andExpect(jsonPath("$[1].substitutions").value(0))
                .andExpect(jsonPath("$[1].totalParticipations").value(2))
                .andExpect(jsonPath("$[1].matchesWon").value(1))
                .andExpect(jsonPath("$[1].winRate").value(50.0))
                .andExpect(jsonPath("$[1].averageRating").value(nullValue()))
                .andExpect(jsonPath("$[1].bestRatedPosition").value(nullValue()))
                .andExpect(jsonPath("$[1].currentSelectionStreak").value(0));
    }

    @Test
    void getAllPlayersStatistics_shouldBreakBestRatedPositionTiesByRatedCountThenEnumOrder() throws Exception {
        Player countTieBreakerPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.MIDFIELDER, false);
        Player enumTieBreakerPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.MIDFIELDER, false);

        Match match1 = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 1, 0);
        Match match2 = saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 2, 1);
        Match match3 = saveMatch(LocalDateTime.of(2026, 3, 15, 15, 0), MatchStatus.PLAYED, 0, 0);

        // Same average (4.0): FORWARD has 2 rated matches vs GOALKEEPER with 1 => FORWARD wins
        saveParticipant(match1, countTieBreakerPlayer, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, 4);
        saveParticipant(match2, countTieBreakerPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 3);
        saveParticipant(match3, countTieBreakerPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 5);

        // Same average (4.0) and same count (1): DEFENDER comes before FORWARD in PlayerPosition enum
        saveParticipant(match1, enumTieBreakerPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 4);
        saveParticipant(match2, enumTieBreakerPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);

        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].playerId").value(countTieBreakerPlayer.getPlayerId()))
                .andExpect(jsonPath("$[0].averageRating").value(4.0))
                .andExpect(jsonPath("$[0].bestRatedPosition").value("FORWARD"))
                .andExpect(jsonPath("$[1].playerId").value(enumTieBreakerPlayer.getPlayerId()))
                .andExpect(jsonPath("$[1].averageRating").value(4.0))
                .andExpect(jsonPath("$[1].bestRatedPosition").value("DEFENDER"));
    }

    @Test
    void getAllPlayersStatistics_shouldComputeCurrentSelectionStreakChronologically() throws Exception {
        Player fullStreakPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.DEFENDER, false);
        Player brokenStreakPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.MIDFIELDER, false);
        Player absentLastMatchPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.FORWARD, false);

        LocalDateTime sameKickoff = LocalDateTime.of(2026, 3, 15, 15, 0);
        Match match1 = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 1, 0);
        Match match2 = saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 2, 0);
        Match match3 = saveMatch(sameKickoff, MatchStatus.PLAYED, 1, 1);
        Match match4 = saveMatch(sameKickoff, MatchStatus.PLAYED, 3, 0);
        // More recent scheduled match must not break the streak
        saveMatch(LocalDateTime.of(2026, 3, 22, 15, 0), MatchStatus.SCHEDULED, null, null);

        saveParticipant(match1, fullStreakPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);
        saveParticipant(match2, fullStreakPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);
        saveParticipant(match3, fullStreakPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);
        saveParticipant(match4, fullStreakPlayer, ParticipationRole.SUBSTITUTE, PlayerPosition.DEFENDER, 4);

        saveParticipant(match1, brokenStreakPlayer, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, 4);
        saveParticipant(match3, brokenStreakPlayer, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, 4);
        saveParticipant(match4, brokenStreakPlayer, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, 4);

        saveParticipant(match1, absentLastMatchPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 4);
        saveParticipant(match2, absentLastMatchPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 4);
        saveParticipant(match3, absentLastMatchPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 4);

        mockMvc.perform(get(PLAYERS_STATISTICS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].playerId").value(fullStreakPlayer.getPlayerId()))
                .andExpect(jsonPath("$[0].currentSelectionStreak").value(4))
                .andExpect(jsonPath("$[1].playerId").value(brokenStreakPlayer.getPlayerId()))
                .andExpect(jsonPath("$[1].currentSelectionStreak").value(2))
                .andExpect(jsonPath("$[2].playerId").value(absentLastMatchPlayer.getPlayerId()))
                .andExpect(jsonPath("$[2].currentSelectionStreak").value(0));
    }

    @Test
    void getPlayerStatistics_shouldReturnStatisticsForRequestedPlayerOnly() throws Exception {
        Player targetPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.MIDFIELDER, false);
        Player otherPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.FORWARD, false);

        Match win1 = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 2, 0);
        Match loss = saveMatch(LocalDateTime.of(2026, 3, 8, 15, 0), MatchStatus.PLAYED, 0, 1);
        Match win2 = saveMatch(LocalDateTime.of(2026, 3, 15, 15, 0), MatchStatus.PLAYED, 3, 2);
        Match scheduled = saveMatch(LocalDateTime.of(2026, 3, 22, 15, 0), MatchStatus.SCHEDULED, null, null);

        saveParticipant(win1, targetPlayer, ParticipationRole.STARTER, PlayerPosition.MIDFIELDER, 5);
        saveParticipant(loss, targetPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);
        saveParticipant(win2, targetPlayer, ParticipationRole.SUBSTITUTE, PlayerPosition.MIDFIELDER, 5);
        saveParticipant(scheduled, targetPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, null);

        saveParticipant(win1, otherPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 1);
        saveParticipant(loss, otherPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 1);

        mockMvc.perform(get(PLAYER_STATISTICS_ENDPOINT, targetPlayer.getPlayerId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.playerId").value(targetPlayer.getPlayerId()))
                .andExpect(jsonPath("$.firstName").value(targetPlayer.getFirstName()))
                .andExpect(jsonPath("$.lastName").value(targetPlayer.getLastName()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.position").value("MIDFIELDER"))
                .andExpect(jsonPath("$.starts").value(2))
                .andExpect(jsonPath("$.substitutions").value(1))
                .andExpect(jsonPath("$.totalParticipations").value(3))
                .andExpect(jsonPath("$.matchesWon").value(2))
                .andExpect(jsonPath("$.winRate").value(66.67))
                .andExpect(jsonPath("$.averageRating").value(4.67))
                .andExpect(jsonPath("$.bestRatedPosition").value("MIDFIELDER"))
                .andExpect(jsonPath("$.currentSelectionStreak").value(3));
    }

    @Test
    void getPlayerStatistics_shouldReturnNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(get(PLAYER_STATISTICS_ENDPOINT, 9999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void getPlayerStatistics_shouldReturnNotFoundForDeletedPlayer() throws Exception {
        Player deletedPlayer = savePlayer(PlayerStatus.ACTIVE, PlayerPosition.FORWARD, true);
        Match playedMatch = saveMatch(LocalDateTime.of(2026, 3, 1, 15, 0), MatchStatus.PLAYED, 2, 1);
        saveParticipant(playedMatch, deletedPlayer, ParticipationRole.STARTER, PlayerPosition.FORWARD, 5);

        mockMvc.perform(get(PLAYER_STATISTICS_ENDPOINT, deletedPlayer.getPlayerId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    private Match saveMatch(LocalDateTime kickoffAt, MatchStatus status, Integer teamScore, Integer opponentScore) {
        return matchRepository.save(Match.builder()
                .kickoffAt(kickoffAt)
                .location(MatchLocation.HOME)
                .address("Stade Municipal, 12 rue du Sport")
                .opponentName("FC Étoile")
                .status(status)
                .teamScore(teamScore)
                .opponentScore(opponentScore)
                .build());
    }

    private Player savePlayer(PlayerStatus status, PlayerPosition position, boolean deleted) {
        int license = nextLicenseNumber++;
        return playerRepository.save(Player.builder()
                .licenseNumber(license)
                .firstName("Prénom" + license)
                .lastName("Nom" + license)
                .birthDate(LocalDate.of(2000, 1, 1))
                .height(180)
                .weight(new BigDecimal("75.0"))
                .status(status)
                .position(position)
                .deleted(deleted)
                .build());
    }

    private void saveParticipant(Match match, Player player, ParticipationRole role, PlayerPosition position, Integer rating) {
        matchParticipantRepository.save(MatchParticipant.builder()
                .match(match)
                .player(player)
                .role(role)
                .position(position)
                .rating(rating)
                .build());
    }
}
