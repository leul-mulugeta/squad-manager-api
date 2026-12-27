package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.PlayerComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerCommentRepository extends JpaRepository<PlayerComment, Integer> {

    List<PlayerComment> findAllByPlayer_PlayerIdOrderByCreatedAtDescCommentIdDesc(Integer playerId);

    Optional<PlayerComment> findByCommentIdAndPlayer_PlayerId(Integer commentId, Integer playerId);
}
