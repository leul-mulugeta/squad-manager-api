package io.github.leulmulugeta.squadmanager.integration;

import io.github.leulmulugeta.squadmanager.MySqlTestConfiguration;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.PlayerComment;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerCommentRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
class PlayerCommentIntegrationTest {

    private static final String COMMENTS_ENDPOINT = "/players/{playerId}/comments";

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

    private int nextLicenseNumber;

    @BeforeEach
    void clearDatabase() {
        playerCommentRepository.deleteAll();
        matchParticipantRepository.deleteAll();
        playerRepository.deleteAll();
        nextLicenseNumber = 1000;
    }

    @Test
    void createComment_shouldReturnCreatedCommentAndPersistIt() throws Exception {
        Player player = savePlayer(false);
        ObjectNode request = commentRequest("  Très bonne séance d'entraînement.  ");

        MvcResult result = mockMvc.perform(post(COMMENTS_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.commentId").isNumber())
                .andExpect(jsonPath("$.content").value("Très bonne séance d'entraînement."))
                .andExpect(jsonPath("$.createdAt").isString())
                .andExpect(jsonPath("$.updatedAt").value(nullValue()))
                .andReturn();

        List<PlayerComment> comments = playerCommentRepository.findAll();
        assertThat(comments).hasSize(1);
        PlayerComment savedComment = comments.getFirst();

        JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString());
        assertThat(savedComment.getCommentId()).isEqualTo(body.get("commentId").asInt());
        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo("http://localhost/players/" + player.getPlayerId() + "/comments/" + savedComment.getCommentId());
        assertThat(savedComment.getContent()).isEqualTo("Très bonne séance d'entraînement.");
        assertThat(savedComment.getCreatedAt()).isEqualTo(LocalDateTime.parse(body.get("createdAt").asString()));
        assertThat(savedComment.getUpdatedAt()).isNull();
    }

    @Test
    void createComment_shouldRejectBlankContentWithoutSaving() throws Exception {
        Player player = savePlayer(false);

        mockMvc.perform(post(COMMENTS_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("   ").toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.content").value("Le contenu du commentaire est obligatoire."));

        assertThat(playerCommentRepository.count()).isZero();
    }

    @Test
    void createComment_shouldRejectContentExceedingMaxLengthWithoutSaving() throws Exception {
        Player player = savePlayer(false);
        String tooLongContent = "a".repeat(501);

        mockMvc.perform(post(COMMENTS_ENDPOINT, player.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest(tooLongContent).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.content").value("Le commentaire ne peut pas dépasser 500 caractères."));

        assertThat(playerCommentRepository.count()).isZero();
    }

    @Test
    void createComment_shouldReturnNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(post(COMMENTS_ENDPOINT, 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Bon match.").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerCommentRepository.count()).isZero();
    }

    @Test
    void createComment_shouldReturnNotFoundForDeletedPlayer() throws Exception {
        Player deletedPlayer = savePlayer(true);

        mockMvc.perform(post(COMMENTS_ENDPOINT, deletedPlayer.getPlayerId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Bon match.").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerCommentRepository.count()).isZero();
    }

    private Player savePlayer(boolean deleted) {
        int license = nextLicenseNumber++;
        return playerRepository.save(Player.builder()
                .licenseNumber(license)
                .firstName("Prénom" + license)
                .lastName("Nom" + license)
                .birthDate(LocalDate.of(2000, 1, 1))
                .height(180)
                .weight(new BigDecimal("75.0"))
                .status(PlayerStatus.ACTIVE)
                .position(PlayerPosition.MIDFIELDER)
                .deleted(deleted)
                .build());
    }

    private ObjectNode commentRequest(String content) {
        return jsonMapper.createObjectNode().put("content", content);
    }
}
