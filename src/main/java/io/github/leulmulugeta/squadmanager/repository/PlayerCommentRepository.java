package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.PlayerComment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerCommentRepository extends JpaRepository<PlayerComment, Integer> {
}
