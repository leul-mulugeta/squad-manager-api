package io.github.leulmulugeta.squadmanager.integration;

import io.github.leulmulugeta.squadmanager.MySqlTestConfiguration;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.UserAccount;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.model.enums.UserRole;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerCommentRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import io.github.leulmulugeta.squadmanager.repository.UserAccountRepository;
import io.github.leulmulugeta.squadmanager.security.TokenGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
class AuthIntegrationTest {

    private static final String LOGIN_ENDPOINT = "/auth/login";
    private static final String PLAYERS_ENDPOINT = "/players";
    private static final String PUBLIC_ENDPOINT = "/bonjour";
    private static final String DEFAULT_PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PlayerCommentRepository playerCommentRepository;

    @Autowired
    private MatchParticipantRepository matchParticipantRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JsonMapper jsonMapper;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    @AfterEach
    void clearDatabase() {
        userAccountRepository.deleteAll();
        playerCommentRepository.deleteAll();
        matchParticipantRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void login_shouldReturnJwtAndAllowAccessToProtectedEndpointForCoach() throws Exception {
        saveUser("coach@test.com", UserRole.COACH, null);

        MvcResult loginResult = mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("coach@test.com", DEFAULT_PASSWORD).toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.email").value("coach@test.com"))
                .andExpect(jsonPath("$.role").value("COACH"))
                .andExpect(jsonPath("$.playerId").value(nullValue()))
                .andReturn();

        String token = jsonMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token").asString();

        mockMvc.perform(get(PLAYERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void login_shouldBeCaseInsensitiveAndReturnPlayerIdForPlayer() throws Exception {
        Player player = savePlayer(1001, false);
        saveUser("player@test.com", UserRole.PLAYER, player);

        mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("  Player@Test.COM  ", DEFAULT_PASSWORD).toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.email").value("player@test.com"))
                .andExpect(jsonPath("$.role").value("PLAYER"))
                .andExpect(jsonPath("$.playerId").value(player.getPlayerId()));
    }

    @Test
    void login_shouldRejectWrongPassword() throws Exception {
        saveUser("coach@test.com", UserRole.COACH, null);

        mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("coach@test.com", "wrong-password").toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Identifiants invalides."));
    }

    @Test
    void login_shouldRejectUnknownEmail() throws Exception {
        mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("unknown@test.com", DEFAULT_PASSWORD).toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Identifiants invalides."));
    }

    @Test
    void login_shouldRejectDeletedPlayerAccount() throws Exception {
        Player deletedPlayer = savePlayer(1002, true);
        saveUser("deleted@test.com", UserRole.PLAYER, deletedPlayer);

        mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("deleted@test.com", DEFAULT_PASSWORD).toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Identifiants invalides."));
    }

    @Test
    void login_shouldRejectInvalidRequestBody() throws Exception {
        mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("not-an-email", "").toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.email").value("L'email doit être valide."))
                .andExpect(jsonPath("$.errors.password").value("Le mot de passe est obligatoire."));
    }

    @Test
    void protectedEndpoint_shouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get(PLAYERS_ENDPOINT))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.detail").value("Authentification requise."));
    }

    @Test
    void protectedEndpoint_shouldReturnUnauthorizedWithInvalidToken() throws Exception {
        mockMvc.perform(get(PLAYERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void protectedEndpoint_shouldReturnUnauthorizedWithExpiredToken() throws Exception {
        saveUser("coach@test.com", UserRole.COACH, null);
        String expiredToken = new TokenGenerator(jwtSecret, Duration.ofSeconds(-1))
                .generateJwtToken("coach@test.com");

        mockMvc.perform(get(PLAYERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void protectedEndpoint_shouldRejectTokenAfterLinkedPlayerIsDeleted() throws Exception {
        Player player = savePlayer(1003, false);
        saveUser("player@test.com", UserRole.PLAYER, player);

        MvcResult loginResult = mockMvc.perform(post(LOGIN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest("player@test.com", DEFAULT_PASSWORD).toString()))
                .andExpect(status().isOk())
                .andReturn();

        String token = jsonMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token").asString();

        player.setDeleted(true);
        playerRepository.save(player);

        mockMvc.perform(get(PLAYERS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void publicEndpoint_shouldBeAccessibleWithoutToken() throws Exception {
        mockMvc.perform(get(PUBLIC_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(content().string("Bonjour le monde !"));
    }

    private Player savePlayer(int licenseNumber, boolean deleted) {
        return playerRepository.save(Player.builder()
                .licenseNumber(licenseNumber)
                .firstName("Alice")
                .lastName("Martin")
                .birthDate(LocalDate.of(2000, 1, 1))
                .height(180)
                .weight(new BigDecimal("72.5"))
                .status(PlayerStatus.ACTIVE)
                .position(PlayerPosition.DEFENDER)
                .deleted(deleted)
                .build());
    }

    private void saveUser(String email, UserRole role, Player player) {
        userAccountRepository.save(UserAccount.builder()
                .email(email)
                .password(passwordEncoder.encode(DEFAULT_PASSWORD))
                .role(role)
                .player(player)
                .build());
    }

    private ObjectNode loginRequest(String email, String password) {
        return jsonMapper.createObjectNode()
                .put("email", email)
                .put("password", password);
    }
}
