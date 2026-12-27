package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.PlayerCommentRequest;
import io.github.leulmulugeta.squadmanager.dto.PlayerCommentResponse;
import io.github.leulmulugeta.squadmanager.exception.PlayerCommentNotFoundException;
import io.github.leulmulugeta.squadmanager.exception.PlayerNotFoundException;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.PlayerComment;
import io.github.leulmulugeta.squadmanager.repository.PlayerCommentRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerCommentService {

    private final PlayerRepository playerRepository;
    private final PlayerCommentRepository playerCommentRepository;

    private static PlayerCommentResponse toResponse(PlayerComment comment) {
        return PlayerCommentResponse.builder()
                .commentId(comment.getCommentId())
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    @Transactional
    public PlayerCommentResponse createComment(Integer playerId, PlayerCommentRequest request) {
        Player player = playerRepository.findByPlayerIdAndDeletedFalse(playerId)
                .orElseThrow(PlayerNotFoundException::new);

        PlayerComment comment = PlayerComment.builder()
                .player(player)
                .content(request.getContent())
                .createdAt(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS))
                .build();

        PlayerComment savedComment = playerCommentRepository.save(comment);
        return toResponse(savedComment);
    }

    @Transactional(readOnly = true)
    public List<PlayerCommentResponse> getComments(Integer playerId) {
        ensureActivePlayerExists(playerId);

        return playerCommentRepository.findAllByPlayer_PlayerIdOrderByCreatedAtDescCommentIdDesc(playerId)
                .stream()
                .map(PlayerCommentService::toResponse)
                .toList();
    }

    @Transactional
    public PlayerCommentResponse updateComment(Integer playerId, Integer commentId, PlayerCommentRequest request) {
        ensureActivePlayerExists(playerId);

        PlayerComment comment = playerCommentRepository.findByCommentIdAndPlayer_PlayerId(commentId, playerId)
                .orElseThrow(PlayerCommentNotFoundException::new);

        comment.setContent(request.getContent());
        comment.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));

        PlayerComment savedComment = playerCommentRepository.save(comment);
        return toResponse(savedComment);
    }

    @Transactional
    public void deleteComment(Integer playerId, Integer commentId) {
        ensureActivePlayerExists(playerId);

        PlayerComment comment = playerCommentRepository.findByCommentIdAndPlayer_PlayerId(commentId, playerId)
                .orElseThrow(PlayerCommentNotFoundException::new);

        playerCommentRepository.delete(comment);
    }

    private void ensureActivePlayerExists(Integer playerId) {
        if (!playerRepository.existsByPlayerIdAndDeletedFalse(playerId)) {
            throw new PlayerNotFoundException();
        }
    }
}
