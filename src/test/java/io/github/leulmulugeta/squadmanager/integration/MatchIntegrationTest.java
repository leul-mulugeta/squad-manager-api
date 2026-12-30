package io.github.leulmulugeta.squadmanager.integration;

import io.github.leulmulugeta.squadmanager.MySqlTestConfiguration;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.MatchParticipant;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.*;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@WithMockUser(roles = "COACH")
class MatchIntegrationTest {

    private static final String MATCHES_ENDPOINT = "/matches";
    private static final String MATCH_ENDPOINT = MATCHES_ENDPOINT + "/{matchId}";
    private static final String CANCEL_MATCH_ENDPOINT = MATCH_ENDPOINT + "/cancel";
    private static final String MATCH_RESULT_ENDPOINT = MATCH_ENDPOINT + "/result";

    @Autowired
    private MockMvc mockMvc;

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
    void clearMatches() {
        matchParticipantRepository.deleteAll();
        matchRepository.deleteAll();
        playerRepository.deleteAll();
        nextLicenseNumber = 1000;
    }

    @Test
    void createMatch_shouldReturnCreatedMatchAndPersistIt() throws Exception {
        ObjectNode request = validRequest();
        request.put("address", " Stade Municipal, 12 rue du Sport ");
        request.put("opponentName", " FC Étoile ");

        MvcResult result = mockMvc.perform(post(MATCHES_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").isNumber())
                .andExpect(jsonPath("$.kickoffAt").value(request.get("kickoffAt").asString()))
                .andExpect(jsonPath("$.location").value("HOME"))
                .andExpect(jsonPath("$.address").value("Stade Municipal, 12 rue du Sport"))
                .andExpect(jsonPath("$.opponentName").value("FC Étoile"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.teamScore").value(nullValue()))
                .andExpect(jsonPath("$.opponentScore").value(nullValue()))
                .andReturn();

        List<Match> matches = matchRepository.findAll();
        assertThat(matches).hasSize(1);
        Match savedMatch = matches.getFirst();
        int returnedId = jsonMapper.readTree(result.getResponse().getContentAsString())
                .get("matchId").asInt();
        assertThat(savedMatch.getMatchId()).isEqualTo(returnedId);
        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo("http://localhost" + MATCHES_ENDPOINT + "/" + savedMatch.getMatchId());
        assertThat(savedMatch.getKickoffAt()).isEqualTo(LocalDateTime.parse(request.get("kickoffAt").asString()));
        assertThat(savedMatch.getLocation()).isEqualTo(MatchLocation.HOME);
        assertThat(savedMatch.getAddress()).isEqualTo("Stade Municipal, 12 rue du Sport");
        assertThat(savedMatch.getOpponentName()).isEqualTo("FC Étoile");
        assertThat(savedMatch.getStatus()).isEqualTo(MatchStatus.SCHEDULED);
        assertThat(savedMatch.getTeamScore()).isNull();
        assertThat(savedMatch.getOpponentScore()).isNull();
    }

    @Test
    void createMatch_shouldReturnOneMessagePerInvalidFieldWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("kickoffAt", formatDateTime(LocalDateTime.now().minusDays(1)));
        request.put("location", "NEUTRAL");
        request.put("address", "   ");
        request.put("opponentName", " A ");

        mockMvc.perform(post(MATCHES_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors.kickoffAt").value("Un match ne peut pas être planifié dans le passé."))
                .andExpect(jsonPath("$.errors.location").value("Le lieu est absent ou invalide."))
                .andExpect(jsonPath("$.errors.address").value("L'adresse est obligatoire."))
                .andExpect(jsonPath("$.errors.opponentName").value("Le nom de l'équipe adverse doit être entre 2 et 50 caractères."));

        assertThat(matchRepository.count()).isZero();
    }

    @Test
    void createMatch_shouldRejectMissingRequiredFieldsWithoutSaving() throws Exception {
        mockMvc.perform(post(MATCHES_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors.kickoffAt").value("La date et l'heure du match sont obligatoires."))
                .andExpect(jsonPath("$.errors.location").value("Le lieu est absent ou invalide."))
                .andExpect(jsonPath("$.errors.address").value("L'adresse est obligatoire."))
                .andExpect(jsonPath("$.errors.opponentName").value("Le nom de l'équipe adverse est obligatoire."));

        assertThat(matchRepository.count()).isZero();
    }

    @Test
    void createMatch_shouldRejectNumericLocationWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("location", 0);

        mockMvc.perform(post(MATCHES_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.location").value("La valeur fournie est invalide."));

        assertThat(matchRepository.count()).isZero();
    }

    @Test
    void createMatch_shouldRejectInvalidKickoffAtFormatWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("kickoffAt", "not-a-date");

        mockMvc.perform(post(MATCHES_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.kickoffAt").value("La valeur fournie est invalide."));

        assertThat(matchRepository.count()).isZero();
    }

    @Test
    void getAllMatches_shouldReturnMatchesOrderedByKickoffAtDesc() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        Match scheduledMatch = matchRepository.save(matchBuilder(now.plusDays(3))
                .opponentName("AS Lyon")
                .build());
        Match playedMatch = matchRepository.save(matchBuilder(now.minusDays(5))
                .opponentName("FC Paris")
                .location(MatchLocation.AWAY)
                .status(MatchStatus.PLAYED)
                .teamScore(2)
                .opponentScore(1)
                .build());
        Match cancelledMatch = matchRepository.save(matchBuilder(now.plusDays(14))
                .opponentName("Olympique Sud")
                .status(MatchStatus.CANCELLED)
                .build());

        mockMvc.perform(get(MATCHES_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].matchId").value(cancelledMatch.getMatchId()))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[1].matchId").value(scheduledMatch.getMatchId()))
                .andExpect(jsonPath("$[1].status").value("SCHEDULED"))
                .andExpect(jsonPath("$[2].matchId").value(playedMatch.getMatchId()))
                .andExpect(jsonPath("$[2].status").value("PLAYED"))
                .andExpect(jsonPath("$[2].teamScore").value(2))
                .andExpect(jsonPath("$[2].opponentScore").value(1));
    }

    @Test
    void getAllMatches_shouldReturnEmptyListWhenNoMatchesExist() throws Exception {
        mockMvc.perform(get(MATCHES_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void getMatch_shouldReturnRequestedMatch() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        matchRepository.save(matchBuilder(now.plusDays(3)).build());
        Match match = matchRepository.save(matchBuilder(now.minusDays(2))
                .location(MatchLocation.AWAY)
                .address("Stade de l'Est")
                .opponentName("RC Nord")
                .status(MatchStatus.PLAYED)
                .teamScore(3)
                .opponentScore(0)
                .build());

        mockMvc.perform(get(MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").value(match.getMatchId()))
                .andExpect(jsonPath("$.kickoffAt").value(formatDateTime(match.getKickoffAt())))
                .andExpect(jsonPath("$.location").value("AWAY"))
                .andExpect(jsonPath("$.address").value("Stade de l'Est"))
                .andExpect(jsonPath("$.opponentName").value("RC Nord"))
                .andExpect(jsonPath("$.status").value("PLAYED"))
                .andExpect(jsonPath("$.teamScore").value(3))
                .andExpect(jsonPath("$.opponentScore").value(0));
    }

    @Test
    void getMatch_shouldReturnNotFoundForMissingMatch() throws Exception {
        int missingMatchId = 1;

        mockMvc.perform(get(MATCH_ENDPOINT, missingMatchId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void updateMatch_shouldOnlyChangeProvidedFieldsAndStripStrings() throws Exception {
        Match match = saveScheduledMatch();
        ObjectNode request = jsonMapper.createObjectNode()
                .put("location", "AWAY")
                .put("opponentName", " RC Nord ");

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").value(match.getMatchId()))
                .andExpect(jsonPath("$.kickoffAt").value(formatDateTime(match.getKickoffAt())))
                .andExpect(jsonPath("$.location").value("AWAY"))
                .andExpect(jsonPath("$.address").value(match.getAddress()))
                .andExpect(jsonPath("$.opponentName").value("RC Nord"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        Match updatedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(updatedMatch.getLocation()).isEqualTo(MatchLocation.AWAY);
        assertThat(updatedMatch.getOpponentName()).isEqualTo("RC Nord");
        assertThat(updatedMatch)
                .usingRecursiveComparison()
                .ignoringFields("location", "opponentName")
                .isEqualTo(match);
    }

    @Test
    void updateMatch_shouldRejectEmptyRequest() throws Exception {
        Match match = saveScheduledMatch();

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatch_shouldRejectExplicitNullField() throws Exception {
        Match match = saveScheduledMatch();

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.address").value("La valeur fournie est invalide."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatch_shouldRejectUnknownLocation() throws Exception {
        Match match = saveScheduledMatch();
        ObjectNode request = jsonMapper.createObjectNode()
                .put("location", "NEUTRAL")
                .put("opponentName", "RC Nord");

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.location").value("La valeur fournie est invalide."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatch_shouldRejectInvalidFieldValues() throws Exception {
        Match match = saveScheduledMatch();
        ObjectNode request = jsonMapper.createObjectNode()
                .put("kickoffAt", formatDateTime(LocalDateTime.now().minusDays(1)))
                .put("address", " A ");

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors.kickoffAt").value("Un match ne peut pas être planifié dans le passé."))
                .andExpect(jsonPath("$.errors.address").value("L'adresse doit être entre 2 et 100 caractères."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatch_shouldReturnNotFoundForMissingMatch() throws Exception {
        int missingMatchId = 1;

        mockMvc.perform(patch(MATCH_ENDPOINT, missingMatchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opponentName\": \"RC Nord\"}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(matchRepository.count()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"PLAYED", "CANCELLED"})
    void updateMatch_shouldRejectNonScheduledMatch(MatchStatus status) throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.plusDays(7))
                .status(status)
                .build());

        mockMvc.perform(patch(MATCH_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opponentName\": \"RC Nord\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Seul un match planifié peut être modifié."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"SCHEDULED", "CANCELLED"})
    void deleteMatch_shouldDeleteNonPlayedMatch(MatchStatus status) throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.plusDays(7))
                .status(status)
                .build());
        Match otherMatch = saveScheduledMatch();

        mockMvc.perform(delete(MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(matchRepository.findById(match.getMatchId())).isEmpty();
        assertThat(matchRepository.findById(otherMatch.getMatchId())).isPresent();

        mockMvc.perform(delete(MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"SCHEDULED", "CANCELLED"})
    void deleteMatch_shouldDeleteAssociatedParticipantsForNonPlayedMatch(MatchStatus status) throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.plusDays(7))
                .status(status)
                .build());
        Match otherMatch = saveScheduledMatch();
        Player player = savePlayer(PlayerStatus.ACTIVE);
        saveParticipant(match, player);
        saveParticipant(otherMatch, player);

        mockMvc.perform(delete(MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(matchRepository.findById(match.getMatchId())).isEmpty();
        assertThat(matchParticipantRepository.findAllByMatch_MatchId(match.getMatchId())).isEmpty();
        assertThat(matchRepository.findById(otherMatch.getMatchId())).isPresent();
        assertThat(matchParticipantRepository.findAllByMatch_MatchId(otherMatch.getMatchId())).hasSize(1);
    }

    @Test
    void deleteMatch_shouldRejectPlayedMatch() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match playedMatch = matchRepository.save(matchBuilder(now.minusDays(2))
                .status(MatchStatus.PLAYED)
                .teamScore(2)
                .opponentScore(1)
                .build());
        saveParticipant(playedMatch, savePlayer(PlayerStatus.ACTIVE));

        mockMvc.perform(delete(MATCH_ENDPOINT, playedMatch.getMatchId()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Impossible de supprimer un match déjà joué."));

        Match storedMatch = matchRepository.findById(playedMatch.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(playedMatch);
        assertThat(matchParticipantRepository.findAllByMatch_MatchId(playedMatch.getMatchId())).hasSize(1);
    }

    @Test
    void deleteMatch_shouldReturnNotFoundForMissingMatch() throws Exception {
        int missingMatchId = 1;

        mockMvc.perform(delete(MATCH_ENDPOINT, missingMatchId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void cancelMatch_shouldCancelScheduledMatch() throws Exception {
        Match match = saveScheduledMatch();

        mockMvc.perform(post(CANCEL_MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").value(match.getMatchId()))
                .andExpect(jsonPath("$.kickoffAt").value(formatDateTime(match.getKickoffAt())))
                .andExpect(jsonPath("$.location").value(match.getLocation().name()))
                .andExpect(jsonPath("$.address").value(match.getAddress()))
                .andExpect(jsonPath("$.opponentName").value(match.getOpponentName()))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.teamScore").value(nullValue()))
                .andExpect(jsonPath("$.opponentScore").value(nullValue()));

        Match cancelledMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(cancelledMatch.getStatus()).isEqualTo(MatchStatus.CANCELLED);
        assertThat(cancelledMatch)
                .usingRecursiveComparison()
                .ignoringFields("status")
                .isEqualTo(match);
    }

    @ParameterizedTest
    @EnumSource(value = MatchStatus.class, names = {"PLAYED", "CANCELLED"})
    void cancelMatch_shouldRejectNonScheduledMatch(MatchStatus status) throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.plusDays(7))
                .status(status)
                .build());

        mockMvc.perform(post(CANCEL_MATCH_ENDPOINT, match.getMatchId()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Seul un match planifié peut être annulé."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void cancelMatch_shouldReturnNotFoundForMissingMatch() throws Exception {
        int missingMatchId = 1;

        mockMvc.perform(post(CANCEL_MATCH_ENDPOINT, missingMatchId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void updateMatchResult_shouldRecordScoresAndMarkMatchAsPlayed() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.minusHours(2)).build());
        saveParticipant(match, savePlayer(PlayerStatus.INJURED));

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 2, \"opponentScore\": 0}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").value(match.getMatchId()))
                .andExpect(jsonPath("$.status").value("PLAYED"))
                .andExpect(jsonPath("$.teamScore").value(2))
                .andExpect(jsonPath("$.opponentScore").value(0));

        Match updatedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(updatedMatch.getStatus()).isEqualTo(MatchStatus.PLAYED);
        assertThat(updatedMatch.getTeamScore()).isEqualTo(2);
        assertThat(updatedMatch.getOpponentScore()).isEqualTo(0);
        assertThat(updatedMatch)
                .usingRecursiveComparison()
                .ignoringFields("status", "teamScore", "opponentScore")
                .isEqualTo(match);
    }

    @Test
    void updateMatchResult_shouldUpdateScoresOfAlreadyPlayedMatch() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.minusDays(2))
                .status(MatchStatus.PLAYED)
                .teamScore(2)
                .opponentScore(0)
                .build());
        saveParticipant(match, savePlayer(PlayerStatus.ACTIVE));

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 3, \"opponentScore\": 1}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.matchId").value(match.getMatchId()))
                .andExpect(jsonPath("$.status").value("PLAYED"))
                .andExpect(jsonPath("$.teamScore").value(3))
                .andExpect(jsonPath("$.opponentScore").value(1));

        Match updatedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(updatedMatch.getStatus()).isEqualTo(MatchStatus.PLAYED);
        assertThat(updatedMatch.getTeamScore()).isEqualTo(3);
        assertThat(updatedMatch.getOpponentScore()).isEqualTo(1);
    }

    @Test
    void updateMatchResult_shouldRejectMatchWithoutLineup() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.minusHours(2)).build());

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 2, \"opponentScore\": 0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_LINEUP_REQUIRED"))
                .andExpect(jsonPath("$.detail").value("Une feuille de match est requise pour enregistrer le résultat."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatchResult_shouldRejectCancelledMatch() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.minusHours(2))
                .status(MatchStatus.CANCELLED)
                .build());

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 1, \"opponentScore\": 0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_STATUS_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Impossible d'enregistrer le résultat d'un match annulé."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatchResult_shouldRejectFutureMatch() throws Exception {
        Match match = saveScheduledMatch();

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 1, \"opponentScore\": 0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_STARTED"))
                .andExpect(jsonPath("$.detail").value("Impossible d'enregistrer le résultat d'un match à venir."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatchResult_shouldRejectInvalidScores() throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Match match = matchRepository.save(matchBuilder(now.minusHours(2)).build());

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, match.getMatchId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": null, \"opponentScore\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors.teamScore").value("Le score de l'équipe est obligatoire."))
                .andExpect(jsonPath("$.errors.opponentScore").value("Le score de l'équipe adverse doit être supérieur ou égal à 0."));

        Match storedMatch = matchRepository.findById(match.getMatchId()).orElseThrow();
        assertThat(storedMatch).usingRecursiveComparison().isEqualTo(match);
    }

    @Test
    void updateMatchResult_shouldReturnNotFoundForMissingMatch() throws Exception {
        int missingMatchId = 1;

        mockMvc.perform(patch(MATCH_RESULT_ENDPOINT, missingMatchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamScore\": 2, \"opponentScore\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MATCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    private Match saveScheduledMatch() {
        return matchRepository.save(matchBuilder(LocalDateTime.now().plusDays(7).truncatedTo(ChronoUnit.SECONDS)).build());
    }

    private Match.MatchBuilder matchBuilder(LocalDateTime kickoffAt) {
        return Match.builder()
                .kickoffAt(kickoffAt)
                .location(MatchLocation.HOME)
                .address("Stade Municipal, 12 rue du Sport")
                .opponentName("FC Étoile");
    }

    private ObjectNode validRequest() {
        return jsonMapper.createObjectNode()
                .put("kickoffAt", formatDateTime(LocalDateTime.now().plusDays(7)))
                .put("location", "HOME")
                .put("address", "Stade Municipal, 12 rue du Sport")
                .put("opponentName", "FC Étoile");
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(dateTime.truncatedTo(ChronoUnit.SECONDS));
    }

    private Player savePlayer(PlayerStatus status) {
        int license = nextLicenseNumber++;
        return playerRepository.save(Player.builder()
                .licenseNumber(license)
                .firstName("Prénom" + license)
                .lastName("Nom" + license)
                .birthDate(LocalDate.of(2000, 1, 1))
                .height(180)
                .weight(new BigDecimal("75.0"))
                .status(status)
                .position(PlayerPosition.GOALKEEPER)
                .build());
    }

    private void saveParticipant(Match match, Player player) {
        matchParticipantRepository.save(MatchParticipant.builder()
                .match(match)
                .player(player)
                .role(ParticipationRole.STARTER)
                .position(PlayerPosition.GOALKEEPER)
                .build());
    }
}
