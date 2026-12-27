package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.MatchParticipant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchParticipantRepository extends JpaRepository<MatchParticipant, Integer> {

    @EntityGraph(attributePaths = "player")
    List<MatchParticipant> findAllByMatch_MatchId(Integer matchId);

    boolean existsByMatch_MatchId(Integer matchId);

    void deleteAllByMatch_MatchId(Integer matchId);
}
