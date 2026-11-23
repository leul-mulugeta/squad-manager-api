package io.github.leulmulugeta.squadmanager.controller;

import io.github.leulmulugeta.squadmanager.dto.CreatePlayerRequest;
import io.github.leulmulugeta.squadmanager.dto.PlayerResponse;
import io.github.leulmulugeta.squadmanager.dto.UpdatePlayerRequest;
import io.github.leulmulugeta.squadmanager.service.PlayerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/players")
@RequiredArgsConstructor
public class PlayerController {

    private final PlayerService playerService;

    @PostMapping
    public ResponseEntity<PlayerResponse> createPlayer(@Valid @RequestBody CreatePlayerRequest request) {
        PlayerResponse response = playerService.createPlayer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{playerId}")
                .buildAndExpand(response.getPlayerId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<List<PlayerResponse>> getAllPlayers() {
        List<PlayerResponse> response = playerService.getAllPlayers();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{playerId}")
    public ResponseEntity<PlayerResponse> getPlayer(@PathVariable Integer playerId) {
        PlayerResponse response = playerService.getPlayer(playerId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{playerId}")
    public ResponseEntity<PlayerResponse> updatePlayer(@PathVariable Integer playerId,
                                                       @Valid @RequestBody UpdatePlayerRequest request) {
        PlayerResponse response = playerService.updatePlayer(playerId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{playerId}")
    public ResponseEntity<Void> deletePlayer(@PathVariable Integer playerId) {
        playerService.deletePlayer(playerId);
        return ResponseEntity.noContent().build();
    }
}
