package io.github.leulmulugeta.squadmanager.controller;

import io.github.leulmulugeta.squadmanager.dto.PlayerCommentRequest;
import io.github.leulmulugeta.squadmanager.dto.PlayerCommentResponse;
import io.github.leulmulugeta.squadmanager.service.PlayerCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/players/{playerId}/comments")
@RequiredArgsConstructor
public class PlayerCommentController {

    private final PlayerCommentService playerCommentService;

    @PostMapping
    public ResponseEntity<PlayerCommentResponse> createComment(@PathVariable Integer playerId,
                                                               @Valid @RequestBody PlayerCommentRequest request) {
        PlayerCommentResponse response = playerCommentService.createComment(playerId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{commentId}")
                .buildAndExpand(response.getCommentId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<List<PlayerCommentResponse>> getComments(@PathVariable Integer playerId) {
        List<PlayerCommentResponse> response = playerCommentService.getComments(playerId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{commentId}")
    public ResponseEntity<PlayerCommentResponse> updateComment(@PathVariable Integer playerId,
                                                               @PathVariable Integer commentId,
                                                               @Valid @RequestBody PlayerCommentRequest request) {
        PlayerCommentResponse response = playerCommentService.updateComment(playerId, commentId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Integer playerId,
                                              @PathVariable Integer commentId) {
        playerCommentService.deleteComment(playerId, commentId);
        return ResponseEntity.noContent().build();
    }
}
