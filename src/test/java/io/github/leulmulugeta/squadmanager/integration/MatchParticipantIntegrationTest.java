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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@WithMockUser(roles = "COACH")
class MatchParticipantIntegrationTest {

    private static final String PARTICIPANTS_ENDPOINT = "/matches/{matchId}/participants";
    private static final String EVALUATIONS_ENDPOINT = "/matches/{matchId}/evaluations";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlayerCommentRepository playerCommentRepository;

    @Autowired
    private MatchParticipantRepository matchParticipantRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private JsonMapper jsonMapper;

    private int nextLicenseNumber;

    @BeforeEach
    void clearDatabase() {
        playerCommentRepository.deleteAll();
        matchParticipantRepository.deleteAll();
        matchRepository.deleteAll();
        playerRepository.deleteAll();
        nextLicenseNumber = 1000;
    }

    @Test
    void getParticipants_shouldReturnOrderedParticipantsForRequestedMatchOnly() throws Exception {
        Match match = saveScheduledMatch();
        Match otherMatch = saveScheduledMatch();
        List<Player> players = saveActivePlayers(4);

        saveParticipant(match, players.get(3), ParticipationRole.SUBSTITUTE, PlayerPosition.GOALKEEPER, null);
        saveParticipant(match, players.get(2), ParticipationRole.STARTER, PlayerPosition.FORWARD, 5);
        saveParticipant(match, players.get(1), ParticipationRole.STARTER, PlayerPosition.DEFENDER, 4);
        saveParticipant(match, players.get(0), ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);
        saveParticipant(otherMatch, players.get(0), ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, 3);

        mockMvc.perform(get(PARTICIPANTS_ENDPOINT, match.getMatchId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].playerId").value(players.get(0).getPlayerId()))
                .andExpect(jsonPath("$[0].firstName").value(players.get(0).getFirstName()))
                .andExpect(jsonPath("$[0].lastName").value(players.get(0).getLastName()))
                .andExpect(jsonPath("$[0].playerStatus").value("ACTIVE"))
                .andExpect(jsonPath("$[0].role").value("STARTER"))
                .andExpect(jsonPath("$[0].position").value("GOALKEEPER"))
                .andExpect(jsonPath("$[0].rating").value(nullValue()))
                .andExpect(jsonPath("$[1].playerId").value(players.get(1).getPlayerId()))
                .andExpect(jsonPath("$[1].role").value("STARTER"))
                .andExpect(jsonPath("$[1].position").value("DEFENDER"))
                .andExpect(jsonPath("$[1].rating").value(4))
                .andExpect(jsonPath("$[2].playerId").value(players.get(2).getPlayerId()))
                .andExpect(jsonPath("$[2].role").value("STARTER"))
                .andExpect(jsonPath("$[2].position").value("FORWARD"))
                .andExpect(jsonPath("$[2].rating").value(5))
                .andExpect(jsonPath("$[3].playerId").value(players.get(3).getPlayerId()))
                .andExpect(jsonPath("$[3].role").value("SUBSTITUTE"))
                .andExpect(jsonPath("$[3].position").value("GOALKEEPER"))
                .andExpect(jsonPath("$[3].rating").value(nullValue()));
    }

    @Test
    void getParticipants_shouldReturnEmptyListWhenMatchHasNoParticipants() throws Exception {
        Match match = saveScheduledMatch();

        mockMvc.perform(get(PARTICIPANTS_ENDPOINT, match.getMatchId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void getParticipants_shouldPreserveSoftDeletedPlayerAndReflectCurrentStatus() throws Exception {
        Match match = saveScheduledMatch();
        Player deletedPlayer = savePlayer(PlayerStatus.ACTIVE, false);
        Player injuredPlayer = savePlayer(PlayerStatus.ACTIVE, false);

        saveParticipant(match, deletedPlayer, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, 4);
        saveParticipant(match, injuredPlayer, ParticipationRole.STARTER, PlayerPosition.DEFENDER, null);

        deletedPlayer.setDeleted(true);
        playerRepository.save(deletedPlayer);
        injuredPlayer.setStatus(PlayerStatus.INJURED);
        playerRepository.save(injuredPlayer);

        mockMvc.perform(get(PARTICIPANTS_ENDPOINT, match.getMatchId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].playerId").value(deletedPlayer.getPlayerId()))
                .andExpect(jsonPath("$[0].rating").value(4))
                .andExpect(jsonPath("$[1].playerId").value(injuredPlayer.getPlayerId()))
                .andExpect(jsonPath("$[1].playerStatus").value("INJURED"));
    }

    @Test
    void getParticipants_shouldReturnNotFoundForMissingMatch() throws Exception {
        mockMvc.perform(get(PARTICIPANTS_ENDPOINT, 9999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void replaceParticipants_shouldSaveStartingElevenOrderedAndAllowCustomPosition() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(11);
        Player forwardPlayingGoalkeeper = players.getFirst();

        ArrayNode request = jsonMapper.createArrayNode();
        for (int i = 10; i >= 1; i--) {
            PlayerPosition position = i >= 8 ? PlayerPosition.FORWARD
                    : i >= 5 ? PlayerPosition.MIDFIELDER
                    : PlayerPosition.DEFENDER;
            request.add(participantNode(players.get(i).getPlayerId(), ParticipationRole.STARTER, position));
        }
        request.add(participantNode(
                forwardPlayingGoalkeeper.getPlayerId(),
                ParticipationRole.STARTER,
                PlayerPosition.GOALKEEPER
        ));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(11))
                .andExpect(jsonPath("$[0].playerId").value(forwardPlayingGoalkeeper.getPlayerId()))
                .andExpect(jsonPath("$[0].firstName").value(forwardPlayingGoalkeeper.getFirstName()))
                .andExpect(jsonPath("$[0].lastName").value(forwardPlayingGoalkeeper.getLastName()))
                .andExpect(jsonPath("$[0].playerStatus").value("ACTIVE"))
                .andExpect(jsonPath("$[0].role").value("STARTER"))
                .andExpect(jsonPath("$[0].position").value("GOALKEEPER"))
                .andExpect(jsonPath("$[0].rating").value(nullValue()))
                .andExpect(jsonPath("$[1].playerId").value(players.get(1).getPlayerId()))
                .andExpect(jsonPath("$[1].position").value("DEFENDER"))
                .andExpect(jsonPath("$[10].playerId").value(players.get(10).getPlayerId()))
                .andExpect(jsonPath("$[10].position").value("FORWARD"));

        List<MatchParticipant> saved = matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId());
        assertThat(saved).hasSize(11);
        assertThat(saved)
                .filteredOn(p -> p.getPlayer().getPlayerId().equals(forwardPlayingGoalkeeper.getPlayerId()))
                .singleElement()
                .satisfies(p -> {
                    assertThat(p.getRole()).isEqualTo(ParticipationRole.STARTER);
                    assertThat(p.getPosition()).isEqualTo(PlayerPosition.GOALKEEPER);
                    assertThat(p.getRating()).isNull();
                });
    }

    @Test
    void replaceParticipants_shouldSaveElevenStartersAndSevenSubstitutesIncludingGoalkeeperSub() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(18);

        ArrayNode request = validLineup(players.subList(0, 11));
        request.add(participantNode(players.get(11).getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.GOALKEEPER));
        for (int i = 12; i < 18; i++) {
            request.add(participantNode(players.get(i).getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.MIDFIELDER));
        }

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(18))
                .andExpect(jsonPath("$[0].role").value("STARTER"))
                .andExpect(jsonPath("$[10].role").value("STARTER"))
                .andExpect(jsonPath("$[11].role").value("SUBSTITUTE"))
                .andExpect(jsonPath("$[11].position").value("GOALKEEPER"))
                .andExpect(jsonPath("$[11].playerId").value(players.get(11).getPlayerId()))
                .andExpect(jsonPath("$[17].role").value("SUBSTITUTE"));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId())).hasSize(18);
    }

    @Test
    void replaceParticipants_shouldReplaceExistingLineupAtomically() throws Exception {
        Match match = saveScheduledMatch();
        Match otherMatch = saveScheduledMatch();
        List<Player> players = saveActivePlayers(18);

        ArrayNode initialLineup = validLineup(players.subList(0, 11));
        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initialLineup.toString()))
                .andExpect(status().isOk());
        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, otherMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initialLineup.toString()))
                .andExpect(status().isOk());

        List<Player> newStarters = new ArrayList<>();
        newStarters.addAll(players.subList(0, 6));
        newStarters.addAll(players.subList(11, 16));
        List<Player> substitutes = players.subList(16, 18);

        ArrayNode replacementLineup = validLineup(newStarters);
        replacementLineup.add(participantNode(substitutes.get(0).getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.DEFENDER));
        replacementLineup.add(participantNode(substitutes.get(1).getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacementLineup.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(13));

        List<Integer> expectedPlayerIds = Stream.concat(newStarters.stream(), substitutes.stream())
                .map(Player::getPlayerId)
                .toList();

        List<MatchParticipant> saved = matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId());
        assertThat(saved)
                .extracting(p -> p.getPlayer().getPlayerId())
                .containsExactlyInAnyOrderElementsOf(expectedPlayerIds);
        assertThat(matchParticipantRepository.findAllByMatch_MatchId(otherMatch.getMatchId())).hasSize(11);
    }

    @Test
    void replaceParticipants_shouldAllowScheduledMatchWithPastKickoffAt() throws Exception {
        LocalDateTime pastKickoff = LocalDateTime.now().minusHours(2).truncatedTo(ChronoUnit.SECONDS);
        Match match = saveMatch(pastKickoff, MatchStatus.SCHEDULED);
        List<Player> players = saveActivePlayers(11);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLineup(players).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(11));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId())).hasSize(11);
    }

    @Test
    void replaceParticipants_shouldReturnNotFoundForMissingMatch() throws Exception {
        List<Player> players = saveActivePlayers(11);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLineup(players).toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"PLAYED", "CANCELLED"})
    void replaceParticipants_shouldRejectNonScheduledMatch(MatchStatus status) throws Exception {
        Match match = saveMatch(LocalDateTime.now().plusDays(3).truncatedTo(ChronoUnit.SECONDS), status);
        List<Player> players = saveActivePlayers(11);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLineup(players).toString()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Seule la feuille de match d'un match planifié peut être modifiée."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectWrongNumberOfStarters() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(12);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match doit contenir exactement 11 titulaires."));

        ArrayNode tenStarters = validLineup(players.subList(0, 11));
        tenStarters.remove(10);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tenStarters.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match doit contenir exactement 11 titulaires."));

        ArrayNode twelveStarters = validLineup(players.subList(0, 11));
        twelveStarters.add(participantNode(players.get(11).getPlayerId(), ParticipationRole.STARTER, PlayerPosition.FORWARD));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(twelveStarters.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match doit contenir exactement 11 titulaires."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectZeroOrTwoStartingGoalkeepers() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(11);

        ArrayNode noGoalkeeper = jsonMapper.createArrayNode();
        for (Player player : players) {
            noGoalkeeper.add(participantNode(player.getPlayerId(), ParticipationRole.STARTER, PlayerPosition.DEFENDER));
        }

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noGoalkeeper.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match doit contenir exactement 1 gardien parmi les titulaires."));

        ArrayNode twoGoalkeepers = validLineup(players);
        ((ObjectNode) twoGoalkeepers.get(1)).put("position", "GOALKEEPER");

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(twoGoalkeepers.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match doit contenir exactement 1 gardien parmi les titulaires."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectMoreThanSevenSubstitutes() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(19);

        ArrayNode request = validLineup(players.subList(0, 11));
        for (int i = 11; i < 19; i++) {
            request.add(participantNode(players.get(i).getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD));
        }

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("La feuille de match ne peut pas contenir plus de 7 remplaçants."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectDuplicatePlayerId() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> players = saveActivePlayers(11);

        ArrayNode request = validLineup(players);
        request.add(participantNode(players.getFirst().getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.DEFENDER));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_LINEUP"))
                .andExpect(jsonPath("$.detail").value("Un joueur ne peut pas apparaître plusieurs fois sur la feuille de match."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectMissingOrSoftDeletedPlayerWithoutModifyingExistingLineup() throws Exception {
        Match match = saveScheduledMatch();
        List<Player> existingPlayers = saveActivePlayers(11);
        Player deletedPlayer = savePlayer(PlayerStatus.ACTIVE, true);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLineup(existingPlayers).toString()))
                .andExpect(status().isOk());

        ArrayNode withUnknownPlayer = validLineup(existingPlayers);
        withUnknownPlayer.add(participantNode(999999, ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withUnknownPlayer.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Un ou plusieurs joueurs n'existent pas."));

        ArrayNode withDeletedPlayer = validLineup(existingPlayers);
        withDeletedPlayer.add(participantNode(deletedPlayer.getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withDeletedPlayer.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Un ou plusieurs joueurs n'existent pas."));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId())).hasSize(11);
    }

    @ParameterizedTest
    @EnumSource(value = PlayerStatus.class, names = {"INJURED", "SUSPENDED", "ABSENT"})
    void replaceParticipants_shouldRejectUnavailablePlayerWithoutModifyingExistingLineup(PlayerStatus status) throws Exception {
        Match match = saveScheduledMatch();
        List<Player> existingPlayers = saveActivePlayers(11);
        Player unavailablePlayer = savePlayer(status, false);

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLineup(existingPlayers).toString()))
                .andExpect(status().isOk());

        ArrayNode request = validLineup(existingPlayers);
        request.add(participantNode(unavailablePlayer.getPlayerId(), ParticipationRole.SUBSTITUTE, PlayerPosition.MIDFIELDER));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_AVAILABLE"))
                .andExpect(jsonPath("$.detail").value("Tous les joueurs de la feuille de match doivent être actifs."));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId())).hasSize(11);
    }

    @Test
    void replaceParticipants_shouldReturnIndexedValidationErrorsForInvalidElements() throws Exception {
        Match match = saveScheduledMatch();

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 1)
                .put("role", "CAPTAIN")
                .put("position", "GOALKEEPER"));
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 0)
                .put("role", "STARTER")
                .putNull("position"));
        request.addNull();

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors['[0].role']").value("Le rôle du joueur est absent ou invalide."))
                .andExpect(jsonPath("$.errors['[1].playerId']").value("L'identifiant du joueur doit être un entier positif."))
                .andExpect(jsonPath("$.errors['[1].position']").value("Le poste du joueur est absent ou invalide."))
                .andExpect(jsonPath("$.errors['[2]']").value("Chaque participant doit être renseigné."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void replaceParticipants_shouldRejectInvalidJsonTypeInsideArray() throws Exception {
        Match match = saveScheduledMatch();

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 1)
                .put("role", 0)
                .put("position", "GOALKEEPER"));

        mockMvc.perform(put(PARTICIPANTS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors['[0].role']").value("La valeur fournie est invalide."));

        assertThat(matchParticipantRepository.count()).isZero();
    }

    @Test
    void updateEvaluations_shouldPartiallyUpdateRatingsAndPreserveUntouchedParticipants() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);
        Match otherPlayedMatch = saveMatch(LocalDateTime.now().minusDays(2).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);
        List<Player> players = saveActivePlayers(3);

        saveParticipant(playedMatch, players.get(0), ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, 3);
        saveParticipant(playedMatch, players.get(1), ParticipationRole.STARTER, PlayerPosition.DEFENDER, null);
        saveParticipant(playedMatch, players.get(2), ParticipationRole.SUBSTITUTE, PlayerPosition.FORWARD, 2);
        saveParticipant(otherPlayedMatch, players.get(0), ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, 1);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(evaluationNode(players.get(0).getPlayerId(), 5));
        request.add(evaluationNode(players.get(1).getPlayerId(), 4));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].playerId").value(players.get(0).getPlayerId()))
                .andExpect(jsonPath("$[0].rating").value(5))
                .andExpect(jsonPath("$[1].playerId").value(players.get(1).getPlayerId()))
                .andExpect(jsonPath("$[1].rating").value(4))
                .andExpect(jsonPath("$[2].playerId").value(players.get(2).getPlayerId()))
                .andExpect(jsonPath("$[2].rating").value(2));

        List<MatchParticipant> saved = matchParticipantRepository.findAllByMatch_MatchId(playedMatch.getMatchId());
        assertThat(saved)
                .extracting(p -> p.getPlayer().getPlayerId(), MatchParticipant::getRating)
                .containsExactlyInAnyOrder(
                        tuple(players.get(0).getPlayerId(), 5),
                        tuple(players.get(1).getPlayerId(), 4),
                        tuple(players.get(2).getPlayerId(), 2)
                );
        assertThat(matchParticipantRepository.findAllByMatch_MatchId(otherPlayedMatch.getMatchId()))
                .singleElement()
                .extracting(MatchParticipant::getRating)
                .isEqualTo(1);
    }

    @Test
    void updateEvaluations_shouldReturnNotFoundForMissingMatch() throws Exception {
        ArrayNode request = jsonMapper.createArrayNode();
        request.add(evaluationNode(1, 4));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"SCHEDULED", "CANCELLED"})
    void updateEvaluations_shouldRejectNonPlayedMatch(MatchStatus status) throws Exception {
        Match match = saveMatch(LocalDateTime.now().plusDays(2).truncatedTo(ChronoUnit.SECONDS), status);
        Player player = savePlayer(PlayerStatus.ACTIVE, false);
        saveParticipant(match, player, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(evaluationNode(player.getPlayerId(), 4));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Seuls les joueurs d'un match joué peuvent être évalués."));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId()))
                .singleElement()
                .extracting(MatchParticipant::getRating)
                .isNull();
    }

    @Test
    void updateEvaluations_shouldRejectEmptyList() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.detail").value("Renseignez au moins une évaluation."));
    }

    @Test
    void updateEvaluations_shouldRejectDuplicatePlayerId() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);
        Player player = savePlayer(PlayerStatus.ACTIVE, false);
        saveParticipant(playedMatch, player, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(evaluationNode(player.getPlayerId(), 4));
        request.add(evaluationNode(player.getPlayerId(), 5));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.detail").value("Un joueur ne peut pas être évalué plusieurs fois dans la même requête."));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(playedMatch.getMatchId()))
                .singleElement()
                .extracting(MatchParticipant::getRating)
                .isNull();
    }

    @Test
    void updateEvaluations_shouldRejectPlayerNotInMatchLineupWithoutPartialSave() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);
        Player participantPlayer = savePlayer(PlayerStatus.ACTIVE, false);
        Player nonParticipantPlayer = savePlayer(PlayerStatus.ACTIVE, false);
        saveParticipant(playedMatch, participantPlayer, ParticipationRole.STARTER, PlayerPosition.GOALKEEPER, null);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(evaluationNode(participantPlayer.getPlayerId(), 5));
        request.add(evaluationNode(nonParticipantPlayer.getPlayerId(), 3));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_PARTICIPANT_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Un ou plusieurs joueurs ne figurent pas sur la feuille de match."));

        assertThat(matchParticipantRepository.findAllByMatch_MatchId(playedMatch.getMatchId()))
                .singleElement()
                .extracting(MatchParticipant::getRating)
                .isNull();
    }

    @Test
    void updateEvaluations_shouldReturnIndexedValidationErrorsForInvalidElements() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 1)
                .putNull("rating"));
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 2)
                .put("rating", 6));
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 0)
                .put("rating", 0));
        request.addNull();

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(5))
                .andExpect(jsonPath("$.errors['[0].rating']").value("La note est obligatoire."))
                .andExpect(jsonPath("$.errors['[1].rating']").value("La note doit être comprise entre 1 et 5."))
                .andExpect(jsonPath("$.errors['[2].playerId']").value("L'identifiant du joueur doit être un entier positif."))
                .andExpect(jsonPath("$.errors['[2].rating']").value("La note doit être comprise entre 1 et 5."))
                .andExpect(jsonPath("$.errors['[3]']").value("Chaque évaluation doit être renseignée."));
    }

    @Test
    void updateEvaluations_shouldRejectDecimalRating() throws Exception {
        Match playedMatch = saveMatch(LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS), MatchStatus.PLAYED);

        ArrayNode request = jsonMapper.createArrayNode();
        request.add(jsonMapper.createObjectNode()
                .put("playerId", 1)
                .put("rating", 4.5));

        mockMvc.perform(patch(EVALUATIONS_ENDPOINT, playedMatch.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors['[0].rating']").value("La valeur fournie est invalide."));
    }

    private Match saveScheduledMatch() {
        return saveMatch(LocalDateTime.now().plusDays(7).truncatedTo(ChronoUnit.SECONDS), MatchStatus.SCHEDULED);
    }

    private Match saveMatch(LocalDateTime kickoffAt, MatchStatus status) {
        return matchRepository.save(Match.builder()
                .kickoffAt(kickoffAt)
                .location(MatchLocation.HOME)
                .address("Stade Municipal, 12 rue du Sport")
                .opponentName("FC Étoile")
                .status(status)
                .build());
    }

    private List<Player> saveActivePlayers(int count) {
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            players.add(savePlayer(PlayerStatus.ACTIVE, false));
        }
        return players;
    }

    private Player savePlayer(PlayerStatus status, boolean deleted) {
        int license = nextLicenseNumber++;
        return playerRepository.save(Player.builder()
                .licenseNumber(license)
                .firstName("Prénom" + license)
                .lastName("Nom" + license)
                .birthDate(LocalDate.of(2000, 1, 1))
                .height(180)
                .weight(new BigDecimal("75.0"))
                .status(status)
                .position(PlayerPosition.FORWARD)
                .deleted(deleted)
                .build());
    }

    private ArrayNode validLineup(List<Player> elevenStarters) {
        ArrayNode array = jsonMapper.createArrayNode();
        array.add(participantNode(elevenStarters.getFirst().getPlayerId(), ParticipationRole.STARTER, PlayerPosition.GOALKEEPER));
        for (int i = 1; i < elevenStarters.size(); i++) {
            PlayerPosition position = i <= 4 ? PlayerPosition.DEFENDER
                    : i <= 7 ? PlayerPosition.MIDFIELDER
                    : PlayerPosition.FORWARD;
            array.add(participantNode(elevenStarters.get(i).getPlayerId(), ParticipationRole.STARTER, position));
        }
        return array;
    }

    private ObjectNode participantNode(Integer playerId, ParticipationRole role, PlayerPosition position) {
        return jsonMapper.createObjectNode()
                .put("playerId", playerId)
                .put("role", role.name())
                .put("position", position.name());
    }

    private ObjectNode evaluationNode(Integer playerId, Integer rating) {
        return jsonMapper.createObjectNode()
                .put("playerId", playerId)
                .put("rating", rating);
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
