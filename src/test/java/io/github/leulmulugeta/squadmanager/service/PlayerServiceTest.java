package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.PlayerResponse;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PlayerServiceTest {

    @Mock
    private PlayerRepository playerRepository;

    @InjectMocks
    private PlayerService playerService;

    @Test
    public void getAllPlayers_shouldReturnPlayerResponses() {
        Player player1 = Player.builder()
                .playerId(1)
                .licenseNumber(1001)
                .firstName("Mike")
                .lastName("Maignan")
                .birthDate(LocalDate.of(1995, 7, 3))
                .height(191)
                .weight(new BigDecimal("89.0"))
                .playerStatus(PlayerStatus.ACTIVE)
                .playerPosition(PlayerPosition.GOALKEEPER)
                .build();

        Player player2 = Player.builder()
                .playerId(2)
                .licenseNumber(1002)
                .firstName("Ibrahima")
                .lastName("Konaté")
                .birthDate(LocalDate.of(1999, 5, 25))
                .height(194)
                .weight(new BigDecimal("95.0"))
                .playerStatus(PlayerStatus.INJURED)
                .playerPosition(PlayerPosition.DEFENDER)
                .build();

        when(playerRepository.findAllByActiveTrue()).thenReturn(List.of(player1, player2));

        List<PlayerResponse> responses = playerService.getAllPlayers();

        assertThat(responses).hasSize(2);

        assertThat(responses.getFirst().getPlayerId()).isEqualTo(1);
        assertThat(responses.getFirst().getLicenseNumber()).isEqualTo(1001);
        assertThat(responses.getFirst().getFirstName()).isEqualTo("Mike");
        assertThat(responses.getFirst().getLastName()).isEqualTo("Maignan");
        assertThat(responses.getFirst().getBirthDate()).isEqualTo(LocalDate.of(1995, 7, 3));
        assertThat(responses.getFirst().getHeight()).isEqualTo(191);
        assertThat(responses.getFirst().getWeight()).isEqualTo(new BigDecimal("89.0"));
        assertThat(responses.getFirst().getPlayerStatus()).isEqualTo(PlayerStatus.ACTIVE);
        assertThat(responses.getFirst().getPlayerPosition()).isEqualTo(PlayerPosition.GOALKEEPER);

        assertThat(responses.getLast().getPlayerId()).isEqualTo(2);
        assertThat(responses.getLast().getFirstName()).isEqualTo("Ibrahima");
    }

    @Test
    public void getAllPlayers_shouldReturnEmptyList() {
        when(playerRepository.findAllByActiveTrue()).thenReturn(List.of());

        List<PlayerResponse> responses = playerService.getAllPlayers();

        assertThat(responses).isEmpty();
    }
}
