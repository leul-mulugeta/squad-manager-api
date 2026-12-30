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
import org.springframework.security.test.context.support.WithMockUser;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@WithMockUser(roles = "COACH")
class PlayerCommentIntegrationTest {

    private static final String COMMENTS_ENDPOINT = "/players/{playerId}/comments";
    private static final String COMMENT_ENDPOINT = COMMENTS_ENDPOINT + "/{commentId}";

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

    @Test
    void getComments_shouldReturnCommentsOrderedNewestFirstForRequestedPlayerOnly() throws Exception {
        Player player = savePlayer(false);
        Player otherPlayer = savePlayer(false);

        LocalDateTime olderTime = LocalDateTime.of(2026, 3, 1, 10, 0, 0);
        LocalDateTime sameTime = LocalDateTime.of(2026, 3, 2, 14, 30, 0);
        LocalDateTime updatedTime = LocalDateTime.of(2026, 3, 3, 9, 15, 0);

        PlayerComment firstAtSameTime = saveComment(player, "Deuxième commentaire", sameTime, null);
        PlayerComment secondAtSameTime = saveComment(player, "Troisième commentaire", sameTime, updatedTime);
        PlayerComment oldest = saveComment(player, "Premier commentaire", olderTime, null);
        saveComment(otherPlayer, "Commentaire autre joueur", LocalDateTime.of(2026, 3, 4, 12, 0, 0), null);

        mockMvc.perform(get(COMMENTS_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].commentId").value(secondAtSameTime.getCommentId()))
                .andExpect(jsonPath("$[0].content").value("Troisième commentaire"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-03-02T14:30:00"))
                .andExpect(jsonPath("$[0].updatedAt").value("2026-03-03T09:15:00"))
                .andExpect(jsonPath("$[1].commentId").value(firstAtSameTime.getCommentId()))
                .andExpect(jsonPath("$[1].content").value("Deuxième commentaire"))
                .andExpect(jsonPath("$[1].createdAt").value("2026-03-02T14:30:00"))
                .andExpect(jsonPath("$[1].updatedAt").value(nullValue()))
                .andExpect(jsonPath("$[2].commentId").value(oldest.getCommentId()))
                .andExpect(jsonPath("$[2].content").value("Premier commentaire"))
                .andExpect(jsonPath("$[2].createdAt").value("2026-03-01T10:00:00"))
                .andExpect(jsonPath("$[2].updatedAt").value(nullValue()));
    }

    @Test
    void getComments_shouldReturnEmptyListWhenPlayerHasNoComments() throws Exception {
        Player player = savePlayer(false);

        mockMvc.perform(get(COMMENTS_ENDPOINT, player.getPlayerId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void getComments_shouldReturnNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(get(COMMENTS_ENDPOINT, 9999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void getComments_shouldReturnNotFoundForDeletedPlayer() throws Exception {
        Player deletedPlayer = savePlayer(true);

        mockMvc.perform(get(COMMENTS_ENDPOINT, deletedPlayer.getPlayerId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void updateComment_shouldUpdateContentAndUpdatedAtWithoutChangingCreatedAt() throws Exception {
        Player player = savePlayer(false);
        LocalDateTime createdAt = LocalDateTime.of(2026, 3, 1, 10, 0, 0);
        PlayerComment comment = saveComment(player, "Commentaire initial", createdAt, null);

        MvcResult result = mockMvc.perform(patch(COMMENT_ENDPOINT, player.getPlayerId(), comment.getCommentId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("  Commentaire modifié  ").toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.commentId").value(comment.getCommentId()))
                .andExpect(jsonPath("$.content").value("Commentaire modifié"))
                .andExpect(jsonPath("$.createdAt").value("2026-03-01T10:00:00"))
                .andExpect(jsonPath("$.updatedAt").isString())
                .andReturn();

        JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString());
        PlayerComment updatedComment = playerCommentRepository.findById(comment.getCommentId()).orElseThrow();
        assertThat(updatedComment.getContent()).isEqualTo("Commentaire modifié");
        assertThat(updatedComment.getCreatedAt()).isEqualTo(createdAt);
        assertThat(updatedComment.getUpdatedAt()).isEqualTo(LocalDateTime.parse(body.get("updatedAt").asString()));
    }

    @Test
    void updateComment_shouldRejectBlankContentWithoutModifyingComment() throws Exception {
        Player player = savePlayer(false);
        LocalDateTime createdAt = LocalDateTime.of(2026, 3, 1, 10, 0, 0);
        PlayerComment comment = saveComment(player, "Commentaire initial", createdAt, null);

        mockMvc.perform(patch(COMMENT_ENDPOINT, player.getPlayerId(), comment.getCommentId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("   ").toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors.content").value("Le contenu du commentaire est obligatoire."));

        PlayerComment storedComment = playerCommentRepository.findById(comment.getCommentId()).orElseThrow();
        assertThat(storedComment.getContent()).isEqualTo("Commentaire initial");
        assertThat(storedComment.getUpdatedAt()).isNull();
    }

    @Test
    void updateComment_shouldReturnNotFoundForMissingComment() throws Exception {
        Player player = savePlayer(false);

        mockMvc.perform(patch(COMMENT_ENDPOINT, player.getPlayerId(), 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Nouveau texte").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_COMMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void updateComment_shouldReturnNotFoundWhenCommentBelongsToAnotherPlayer() throws Exception {
        Player player = savePlayer(false);
        Player otherPlayer = savePlayer(false);
        PlayerComment otherComment = saveComment(otherPlayer, "Texte original", LocalDateTime.of(2026, 3, 1, 10, 0, 0), null);

        mockMvc.perform(patch(COMMENT_ENDPOINT, player.getPlayerId(), otherComment.getCommentId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Tentative de modification").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_COMMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        PlayerComment storedComment = playerCommentRepository.findById(otherComment.getCommentId()).orElseThrow();
        assertThat(storedComment.getContent()).isEqualTo("Texte original");
        assertThat(storedComment.getUpdatedAt()).isNull();
    }

    @Test
    void updateComment_shouldReturnNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(patch(COMMENT_ENDPOINT, 9999, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Nouveau texte").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void updateComment_shouldReturnNotFoundForDeletedPlayer() throws Exception {
        Player deletedPlayer = savePlayer(true);
        PlayerComment comment = saveComment(deletedPlayer, "Texte original", LocalDateTime.of(2026, 3, 1, 10, 0, 0), null);

        mockMvc.perform(patch(COMMENT_ENDPOINT, deletedPlayer.getPlayerId(), comment.getCommentId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentRequest("Nouveau texte").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        PlayerComment storedComment = playerCommentRepository.findById(comment.getCommentId()).orElseThrow();
        assertThat(storedComment.getContent()).isEqualTo("Texte original");
        assertThat(storedComment.getUpdatedAt()).isNull();
    }

    @Test
    void deleteComment_shouldDeleteOnlyRequestedComment() throws Exception {
        Player player = savePlayer(false);
        LocalDateTime createdAt = LocalDateTime.of(2026, 3, 1, 10, 0, 0);
        PlayerComment commentToDelete = saveComment(player, "À supprimer", createdAt, null);
        PlayerComment remainingComment = saveComment(player, "À conserver", createdAt.plusHours(1), null);

        mockMvc.perform(delete(COMMENT_ENDPOINT, player.getPlayerId(), commentToDelete.getCommentId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(playerCommentRepository.existsById(commentToDelete.getCommentId())).isFalse();
        assertThat(playerCommentRepository.existsById(remainingComment.getCommentId())).isTrue();
    }

    @Test
    void deleteComment_shouldReturnNotFoundForMissingComment() throws Exception {
        Player player = savePlayer(false);

        mockMvc.perform(delete(COMMENT_ENDPOINT, player.getPlayerId(), 9999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_COMMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void deleteComment_shouldReturnNotFoundWhenCommentBelongsToAnotherPlayer() throws Exception {
        Player player = savePlayer(false);
        Player otherPlayer = savePlayer(false);
        PlayerComment otherComment = saveComment(otherPlayer, "Texte original", LocalDateTime.of(2026, 3, 1, 10, 0, 0), null);

        mockMvc.perform(delete(COMMENT_ENDPOINT, player.getPlayerId(), otherComment.getCommentId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_COMMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerCommentRepository.existsById(otherComment.getCommentId())).isTrue();
    }

    @Test
    void deleteComment_shouldReturnNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(delete(COMMENT_ENDPOINT, 9999, 1))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void deleteComment_shouldReturnNotFoundForDeletedPlayer() throws Exception {
        Player deletedPlayer = savePlayer(true);
        PlayerComment comment = saveComment(deletedPlayer, "Texte original", LocalDateTime.of(2026, 3, 1, 10, 0, 0), null);

        mockMvc.perform(delete(COMMENT_ENDPOINT, deletedPlayer.getPlayerId(), comment.getCommentId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(playerCommentRepository.existsById(comment.getCommentId())).isTrue();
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

    private PlayerComment saveComment(Player player, String content, LocalDateTime createdAt, LocalDateTime updatedAt) {
        return playerCommentRepository.save(PlayerComment.builder()
                .player(player)
                .content(content)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build());
    }

    private ObjectNode commentRequest(String content) {
        return jsonMapper.createObjectNode().put("content", content);
    }
}
