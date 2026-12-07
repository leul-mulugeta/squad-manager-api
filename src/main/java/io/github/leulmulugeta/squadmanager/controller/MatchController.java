package io.github.leulmulugeta.squadmanager.controller;

import io.github.leulmulugeta.squadmanager.dto.CreateMatchRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchResponse;
import io.github.leulmulugeta.squadmanager.dto.UpdateMatchRequest;
import io.github.leulmulugeta.squadmanager.dto.UpdateMatchResultRequest;
import io.github.leulmulugeta.squadmanager.service.MatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @PostMapping
    public ResponseEntity<MatchResponse> createMatch(@Valid @RequestBody CreateMatchRequest request) {
        MatchResponse response = matchService.createMatch(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{matchId}")
                .buildAndExpand(response.getMatchId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<List<MatchResponse>> getAllMatches() {
        List<MatchResponse> response = matchService.getAllMatches();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{matchId}")
    public ResponseEntity<MatchResponse> getMatch(@PathVariable Integer matchId) {
        MatchResponse response = matchService.getMatch(matchId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{matchId}")
    public ResponseEntity<MatchResponse> updateMatch(@PathVariable Integer matchId,
                                                     @Valid @RequestBody UpdateMatchRequest request) {
        MatchResponse response = matchService.updateMatch(matchId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{matchId}")
    public ResponseEntity<Void> deleteMatch(@PathVariable Integer matchId) {
        matchService.deleteMatch(matchId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{matchId}/cancel")
    public ResponseEntity<MatchResponse> cancelMatch(@PathVariable Integer matchId) {
        MatchResponse response = matchService.cancelMatch(matchId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{matchId}/result")
    public ResponseEntity<MatchResponse> updateMatchResult(@PathVariable Integer matchId,
                                                           @Valid @RequestBody UpdateMatchResultRequest request) {
        MatchResponse response = matchService.updateMatchResult(matchId, request);
        return ResponseEntity.ok(response);
    }
}
