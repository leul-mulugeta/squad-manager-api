package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Integer> {

    List<Player> findAllByActiveTrue();

    boolean existsByLicenseNumber(Integer licenseNumber);

    Optional<Player> findByPlayerIdAndActiveTrue(Integer playerId);
}
