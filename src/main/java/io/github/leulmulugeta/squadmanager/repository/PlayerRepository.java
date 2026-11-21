package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.Player;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Integer> {

    boolean existsByLicenseNumber(Integer licenseNumber);

    List<Player> findAllByActiveTrue();

    Optional<Player> findByPlayerIdAndActiveTrue(Integer playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Player> findForUpdateByPlayerIdAndActiveTrue(Integer playerId);
}
