package io.github.leulmulugeta.squadmanager.integration;

import io.github.leulmulugeta.squadmanager.MySqlTestConfiguration;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerCommentRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@WithMockUser(roles = "COACH")
class PlayerIntegrationTest {

    private static final String PLAYERS_ENDPOINT = "/players";
    private static final String PLAYER_ENDPOINT = PLAYERS_ENDPOINT + "/{playerId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlayerCommentRepository playerCommentRepository;

    @Autowired
    private MatchParticipantRepository matchParticipantRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private JsonMapper jsonMapper;

    @BeforeEach
    void clearPlayers() {
        playerCommentRepository.deleteAll();
        matchParticipantRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void createPlayer_shouldReturnCreatedPlayerAndPersistIt() throws Exception {
        ObjectNode request = validRequest();
        request.put("firstName", " Alice ");
        request.put("lastName", " Martin ");

        MvcResult result = mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.playerId").isNumber())
                .andExpect(jsonPath("$.licenseNumber").value(1001))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.lastName").value("Martin"))
                .andExpect(jsonPath("$.birthDate").value(request.get("birthDate").asString()))
                .andExpect(jsonPath("$.height").value(180))
                .andExpect(jsonPath("$.weight").value(72.5))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.position").value("DEFENDER"))
                .andReturn();

        List<Player> players = playerRepository.findAll();
        assertThat(players).hasSize(1);
        Player savedPlayer = players.getFirst();
        int returnedId = jsonMapper.readTree(result.getResponse().getContentAsString())
                .get("playerId").asInt();
        assertThat(savedPlayer.getPlayerId()).isEqualTo(returnedId);
        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo("http://localhost" + PLAYERS_ENDPOINT + "/" + savedPlayer.getPlayerId());
        assertThat(savedPlayer.getLicenseNumber()).isEqualTo(1001);
        assertThat(savedPlayer.getFirstName()).isEqualTo("Alice");
        assertThat(savedPlayer.getLastName()).isEqualTo("Martin");
        assertThat(savedPlayer.getBirthDate()).isEqualTo(LocalDate.parse(request.get("birthDate").asString()));
        assertThat(savedPlayer.getHeight()).isEqualTo(180);
        assertThat(savedPlayer.getWeight()).isEqualByComparingTo("72.5");
        assertThat(savedPlayer.getStatus()).isEqualTo(PlayerStatus.ACTIVE);
        assertThat(savedPlayer.getPosition()).isEqualTo(PlayerPosition.DEFENDER);
        assertThat(savedPlayer.isDeleted()).isFalse();
    }

    @Test
    void createPlayer_shouldRejectDuplicateLicenseInApiAndDatabase() throws Exception {
        ObjectNode request = validRequest();
        mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isCreated());

        mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("LICENSE_NUMBER_ALREADY_USED"))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerRepository.count()).isEqualTo(1);

        Player duplicate = Player.builder()
                .licenseNumber(1001)
                .firstName("Bob")
                .lastName("Dupont")
                .birthDate(LocalDate.parse(request.get("birthDate").asString()))
                .height(185)
                .weight(new BigDecimal("80.0"))
                .status(PlayerStatus.ACTIVE)
                .position(PlayerPosition.FORWARD)
                .build();

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> playerRepository.saveAndFlush(duplicate));
        assertThat(exception.getCause()).isInstanceOf(ConstraintViolationException.class);
        ConstraintViolationException violation = (ConstraintViolationException) exception.getCause();
        assertThat(violation.getConstraintName()).endsWith("uk_player_license_number");
        assertThat(playerRepository.count()).isEqualTo(1);
        assertThat(playerRepository.findAll().getFirst().getFirstName()).isEqualTo("Alice");
    }

    @Test
    void createPlayer_shouldReturnOneMessagePerInvalidFieldWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("firstName", "");
        request.put("birthDate", LocalDate.now().minusYears(101).toString());
        request.put("height", -1);
        request.put("weight", new BigDecimal("72.55"));

        mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors.firstName").value("Le prenom est obligatoire."))
                .andExpect(jsonPath("$.errors.birthDate").value("L'âge doit être compris entre 5 et 100 ans."))
                .andExpect(jsonPath("$.errors.height").value("La taille doit être comprise entre 100 et 250 cm."))
                .andExpect(jsonPath("$.errors.weight").value("Le poids doit avoir au maximum une décimale."));

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void createPlayer_shouldRejectDecimalHeightWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("height", new BigDecimal("180.5"));

        mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.height").value("La valeur fournie est invalide."));

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void createPlayer_shouldRejectNumericPositionWithoutSaving() throws Exception {
        ObjectNode request = validRequest();
        request.put("position", 0);

        mockMvc.perform(post(PLAYERS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.position").value("La valeur fournie est invalide."));

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void getAllPlayers_shouldHideInactivePlayersWithoutDeletingThem() throws Exception {
        Player activePlayer = savePlayer(1001);
        Player inactivePlayer = saveDeletedPlayer(1002);

        mockMvc.perform(get(PLAYERS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].playerId").value(activePlayer.getPlayerId()));

        Player storedInactivePlayer = playerRepository.findById(inactivePlayer.getPlayerId()).orElseThrow();
        assertThat(storedInactivePlayer.isDeleted()).isTrue();
    }

    @Test
    void getPlayer_shouldReturnRequestedActivePlayer() throws Exception {
        savePlayer(1001);
        Player player = savePlayer(1002);

        mockMvc.perform(get(PLAYER_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.playerId").value(player.getPlayerId()))
                .andExpect(jsonPath("$.licenseNumber").value(player.getLicenseNumber()))
                .andExpect(jsonPath("$.firstName").value(player.getFirstName()))
                .andExpect(jsonPath("$.lastName").value(player.getLastName()))
                .andExpect(jsonPath("$.birthDate").value(player.getBirthDate().toString()))
                .andExpect(jsonPath("$.height").value(player.getHeight()))
                .andExpect(jsonPath("$.weight").value(player.getWeight().doubleValue()))
                .andExpect(jsonPath("$.status").value(player.getStatus().name()))
                .andExpect(jsonPath("$.position").value(player.getPosition().name()));
    }

    @Test
    void getPlayer_shouldReturnNotFoundForMissingPlayer() throws Exception {
        int missingPlayerId = 1;

        mockMvc.perform(get(PLAYER_ENDPOINT, missingPlayerId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void getPlayer_shouldReturnNotFoundForInactivePlayer() throws Exception {
        Player inactivePlayer = saveDeletedPlayer(1001);

        mockMvc.perform(get(PLAYER_ENDPOINT, inactivePlayer.getPlayerId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Player storedInactivePlayer = playerRepository.findById(inactivePlayer.getPlayerId()).orElseThrow();
        assertThat(storedInactivePlayer.isDeleted()).isTrue();
    }

    @Test
    void updatePlayer_shouldKeepCurrentLicenseAndOnlyChangeProvidedFields() throws Exception {
        Player player = savePlayer(1001);
        ObjectNode request = jsonMapper.createObjectNode()
                .put("firstName", "Claire")
                .put("licenseNumber", player.getLicenseNumber());

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.playerId").value(player.getPlayerId()))
                .andExpect(jsonPath("$.licenseNumber").value(player.getLicenseNumber()))
                .andExpect(jsonPath("$.firstName").value("Claire"))
                .andExpect(jsonPath("$.height").value(player.getHeight()));

        Player updatedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(updatedPlayer.getFirstName()).isEqualTo("Claire");
        assertThat(updatedPlayer).usingRecursiveComparison().ignoringFields("firstName").isEqualTo(player);
    }

    @Test
    void updatePlayer_shouldPersistAnAvailableLicense() throws Exception {
        Player player = savePlayer(1001);
        int newLicenseNumber = 1002;

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licenseNumber\": %s}".formatted(newLicenseNumber)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.playerId").value(player.getPlayerId()))
                .andExpect(jsonPath("$.licenseNumber").value(newLicenseNumber));

        Player updatedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(updatedPlayer.getLicenseNumber()).isEqualTo(newLicenseNumber);
    }

    @Test
    void updatePlayer_shouldRejectDuplicateLicenseWithoutApplyingChanges() throws Exception {
        Player player = savePlayer(1001);
        Player otherPlayer = savePlayer(1002);
        ObjectNode request = jsonMapper.createObjectNode()
                .put("licenseNumber", otherPlayer.getLicenseNumber())
                .put("firstName", "Claire");

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("LICENSE_NUMBER_ALREADY_USED"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Player storedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(storedPlayer.getLicenseNumber()).isEqualTo(player.getLicenseNumber());
        assertThat(storedPlayer.getFirstName()).isEqualTo(player.getFirstName());
    }

    @Test
    void updatePlayer_shouldRejectEmptyRequest() throws Exception {
        Player player = savePlayer(1001);

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Player storedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(storedPlayer).usingRecursiveComparison().isEqualTo(player);
    }

    @Test
    void updatePlayer_shouldRejectExplicitNullFirstName() throws Exception {
        Player player = savePlayer(1001);

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.firstName").value("La valeur fournie est invalide."));

        Player storedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(storedPlayer).usingRecursiveComparison().isEqualTo(player);
    }

    @Test
    void updatePlayer_shouldRejectOutOfRangeHeight() throws Exception {
        Player player = savePlayer(1001);

        mockMvc.perform(patch(PLAYER_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"height\": 50}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors.height").value("La taille doit être comprise entre 100 et 250 cm."));

        Player storedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(storedPlayer).usingRecursiveComparison().isEqualTo(player);
    }

    @Test
    void updatePlayer_shouldReturnNotFoundForMissingPlayer() throws Exception {
        int missingPlayerId = 1;

        mockMvc.perform(patch(PLAYER_ENDPOINT, missingPlayerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Claire\"}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void updatePlayer_shouldReturnNotFoundForInactivePlayer() throws Exception {
        Player inactivePlayer = saveDeletedPlayer(1001);

        mockMvc.perform(patch(PLAYER_ENDPOINT, inactivePlayer.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Claire\"}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Player storedInactivePlayer = playerRepository.findById(inactivePlayer.getPlayerId()).orElseThrow();
        assertThat(storedInactivePlayer).usingRecursiveComparison().isEqualTo(inactivePlayer);
    }

    @Test
    void deletePlayer_shouldArchiveActivePlayerAndHideItFromList() throws Exception {
        Player player = savePlayer(1001);
        Player otherPlayer = savePlayer(1002);

        mockMvc.perform(delete(PLAYER_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Player archivedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(archivedPlayer.isDeleted()).isTrue();

        mockMvc.perform(get(PLAYERS_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].playerId").value(otherPlayer.getPlayerId()));
    }

    @Test
    void deletePlayer_shouldReturnNotFoundForMissingPlayer() throws Exception {
        int missingPlayerId = 1;

        mockMvc.perform(delete(PLAYER_ENDPOINT, missingPlayerId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerRepository.count()).isZero();
    }

    @Test
    void deletePlayer_shouldReturnNotFoundWhenDeletedAgain() throws Exception {
        Player player = savePlayer(1001);

        mockMvc.perform(delete(PLAYER_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete(PLAYER_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        Player archivedPlayer = playerRepository.findById(player.getPlayerId()).orElseThrow();
        assertThat(archivedPlayer.isDeleted()).isTrue();
    }

    private Player savePlayer(int licenseNumber) {
        return playerRepository.save(playerBuilder(licenseNumber).build());
    }

    private Player saveDeletedPlayer(int licenseNumber) {
        return playerRepository.save(playerBuilder(licenseNumber).deleted(true).build());
    }

    private Player.PlayerBuilder playerBuilder(int licenseNumber) {
        return Player.builder()
                .licenseNumber(licenseNumber)
                .firstName("Alice")
                .lastName("Martin")
                .birthDate(LocalDate.now().minusYears(25))
                .height(180)
                .weight(new BigDecimal("72.5"))
                .status(PlayerStatus.ACTIVE)
                .position(PlayerPosition.DEFENDER);
    }

    private ObjectNode validRequest() {
        return jsonMapper.createObjectNode()
                .put("licenseNumber", 1001)
                .put("firstName", "Alice")
                .put("lastName", "Martin")
                .put("birthDate", LocalDate.now().minusYears(25).toString())
                .put("height", 180)
                .put("weight", new BigDecimal("72.5"))
                .put("status", "ACTIVE")
                .put("position", "DEFENDER");
    }
}
