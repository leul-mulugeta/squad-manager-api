package io.github.leulmulugeta.squadmanager.repository;

import io.github.leulmulugeta.squadmanager.model.Player;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Integer> {

    boolean existsByLicenseNumber(Integer licenseNumber);

    boolean existsByPlayerIdAndDeletedFalse(Integer playerId);

    List<Player> findAllByDeletedFalse();

    List<Player> findAllByDeletedFalseOrderByPlayerIdAsc();

    List<Player> findAllByPlayerIdInAndDeletedFalse(Collection<Integer> playerIds);

    Optional<Player> findByPlayerIdAndDeletedFalse(Integer playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Player> findForUpdateByPlayerIdAndDeletedFalse(Integer playerId);
}
