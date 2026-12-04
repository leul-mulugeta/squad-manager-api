package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.Match;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchRepository extends JpaRepository<Match, Integer> {
}
