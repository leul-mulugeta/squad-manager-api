package io.github.leulmulugeta.squadmanager.controller;

import io.github.leulmulugeta.squadmanager.dto.MatchEvaluationRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchParticipantRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchParticipantResponse;
import io.github.leulmulugeta.squadmanager.service.MatchParticipantService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/matches/{matchId}")
@RequiredArgsConstructor
public class MatchParticipantController {

    private final MatchParticipantService matchParticipantService;

    @GetMapping("/participants")
    public ResponseEntity<List<MatchParticipantResponse>> getParticipants(@PathVariable Integer matchId) {
        List<MatchParticipantResponse> response = matchParticipantService.getParticipants(matchId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/participants")
    public ResponseEntity<List<MatchParticipantResponse>> replaceParticipants(
            @PathVariable Integer matchId,
            @Valid @RequestBody List<@NotNull(message = "Chaque participant doit être renseigné.") MatchParticipantRequest> requests) {
        List<MatchParticipantResponse> response = matchParticipantService.replaceParticipants(matchId, requests);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/evaluations")
    public ResponseEntity<List<MatchParticipantResponse>> updateEvaluations(
            @PathVariable Integer matchId,
            @Valid @RequestBody List<@NotNull(message = "Chaque évaluation doit être renseignée.") MatchEvaluationRequest> requests) {
        List<MatchParticipantResponse> response = matchParticipantService.updateEvaluations(matchId, requests);
        return ResponseEntity.ok(response);
    }
}
