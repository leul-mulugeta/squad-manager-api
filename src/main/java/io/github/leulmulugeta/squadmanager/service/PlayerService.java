package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.CreatePlayerRequest;
import io.github.leulmulugeta.squadmanager.dto.PlayerResponse;
import io.github.leulmulugeta.squadmanager.dto.UpdatePlayerRequest;
import io.github.leulmulugeta.squadmanager.exception.EmptyUpdateException;
import io.github.leulmulugeta.squadmanager.exception.LicenseNumberAlreadyUsedException;
import io.github.leulmulugeta.squadmanager.exception.PlayerNotFoundException;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;

    private static PlayerResponse toResponse(Player player) {
        return PlayerResponse.builder()
                .playerId(player.getPlayerId())
                .licenseNumber(player.getLicenseNumber())
                .firstName(player.getFirstName())
                .lastName(player.getLastName())
                .birthDate(player.getBirthDate())
                .height(player.getHeight())
                .weight(player.getWeight())
                .playerStatus(player.getPlayerStatus())
                .playerPosition(player.getPlayerPosition())
                .build();
    }

    @Transactional
    public PlayerResponse createPlayer(CreatePlayerRequest request) {
        if (playerRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new LicenseNumberAlreadyUsedException();
        }

        Player player = Player.builder()
                .licenseNumber(request.getLicenseNumber())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .birthDate(request.getBirthDate())
                .height(request.getHeight())
                .weight(request.getWeight())
                .playerStatus(request.getPlayerStatus())
                .playerPosition(request.getPlayerPosition())
                .build();

        Player savedPlayer = playerRepository.save(player);
        return PlayerService.toResponse(savedPlayer);
    }

    @Transactional(readOnly = true)
    public List<PlayerResponse> getAllPlayers() {
        List<Player> players = playerRepository.findAllByActiveTrue();

        return players.stream()
                .map(PlayerService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlayerResponse getPlayer(Integer playerId) {
        Player player = playerRepository.findByPlayerIdAndActiveTrue(playerId)
                .orElseThrow(PlayerNotFoundException::new);

        return PlayerService.toResponse(player);
    }

    @Transactional
    public PlayerResponse updatePlayer(Integer playerId, UpdatePlayerRequest request) {
        Integer requestLicenseNumber = request.getLicenseNumber();

        if (!request.hasChanges()) {
            throw new EmptyUpdateException();
        }

        Player player = playerRepository.findForUpdateByPlayerIdAndActiveTrue(playerId)
                .orElseThrow(PlayerNotFoundException::new);

        if (requestLicenseNumber != null) {
            if (!requestLicenseNumber.equals(player.getLicenseNumber())
                    && playerRepository.existsByLicenseNumber(requestLicenseNumber)) {
                throw new LicenseNumberAlreadyUsedException();
            }

            player.setLicenseNumber(requestLicenseNumber);
        }

        if (request.getFirstName() != null) {
            player.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null) {
            player.setLastName(request.getLastName());
        }

        if (request.getBirthDate() != null) {
            player.setBirthDate(request.getBirthDate());
        }

        if (request.getHeight() != null) {
            player.setHeight(request.getHeight());
        }

        if (request.getWeight() != null) {
            player.setWeight(request.getWeight());
        }

        if (request.getPlayerStatus() != null) {
            player.setPlayerStatus(request.getPlayerStatus());
        }

        if (request.getPlayerPosition() != null) {
            player.setPlayerPosition(request.getPlayerPosition());
        }

        Player savedPlayer = playerRepository.save(player);
        return PlayerService.toResponse(savedPlayer);
    }

    @Transactional
    public void deletePlayer(Integer playerId) {
        Player player = playerRepository.findForUpdateByPlayerIdAndActiveTrue(playerId)
                .orElseThrow(PlayerNotFoundException::new);

        player.setActive(false);
        playerRepository.save(player);
    }
}
