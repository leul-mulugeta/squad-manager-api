package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Integer> {

    List<Match> findAllByOrderByKickoffAtDesc();

    List<Match> findAllByStatus(MatchStatus status);

    List<Match> findAllByStatusOrderByKickoffAtAscMatchIdAsc(MatchStatus status);
}
