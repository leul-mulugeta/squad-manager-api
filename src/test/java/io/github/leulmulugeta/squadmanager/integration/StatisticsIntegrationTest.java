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
class StatisticsIntegrationTest {

    private static final String TEAM_STATISTICS_ENDPOINT = "/statistics/team";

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
