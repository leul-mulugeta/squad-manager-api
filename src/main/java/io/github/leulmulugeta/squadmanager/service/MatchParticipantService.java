package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.MatchParticipantRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchParticipantResponse;
import io.github.leulmulugeta.squadmanager.exception.*;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.MatchParticipant;
import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import io.github.leulmulugeta.squadmanager.model.enums.ParticipationRole;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchParticipantService {

    private static final int REQUIRED_STARTERS = 11;
    private static final int REQUIRED_STARTING_GOALKEEPERS = 1;
    private static final int MAX_SUBSTITUTES = 7;

    private static final Comparator<MatchParticipant> PARTICIPANT_ORDER = Comparator
            .comparingInt((MatchParticipant p) -> p.getRole().ordinal())
            .thenComparingInt(p -> p.getPosition().ordinal())
            .thenComparing(p -> p.getPlayer().getPlayerId());

    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final MatchParticipantRepository matchParticipantRepository;

    private static MatchParticipantResponse toResponse(MatchParticipant participant) {
        Player player = participant.getPlayer();
        return MatchParticipantResponse.builder()
                .playerId(player.getPlayerId())
                .firstName(player.getFirstName())
                .lastName(player.getLastName())
                .playerStatus(player.getStatus())
                .role(participant.getRole())
                .position(participant.getPosition())
                .rating(participant.getRating())
                .build();
    }

    private static Set<Integer> validateLineup(List<MatchParticipantRequest> requests) {
        Set<Integer> seenPlayerIds = new HashSet<>();
        int starters = 0;
        int startingGoalkeepers = 0;
        int substitutes = 0;

        for (MatchParticipantRequest request : requests) {
            if (!seenPlayerIds.add(request.getPlayerId())) {
                throw new InvalidMatchLineupException("Un joueur ne peut pas apparaître plusieurs fois sur la feuille de match.");
            }

            if (request.getRole() == ParticipationRole.STARTER) {
                starters++;
                if (request.getPosition() == PlayerPosition.GOALKEEPER) {
                    startingGoalkeepers++;
                }
            } else {
                substitutes++;
            }
        }

        if (starters != REQUIRED_STARTERS) {
            throw new InvalidMatchLineupException("La feuille de match doit contenir exactement 11 titulaires.");
        }

        if (startingGoalkeepers != REQUIRED_STARTING_GOALKEEPERS) {
            throw new InvalidMatchLineupException("La feuille de match doit contenir exactement 1 gardien parmi les titulaires.");
        }

        if (substitutes > MAX_SUBSTITUTES) {
            throw new InvalidMatchLineupException("La feuille de match ne peut pas contenir plus de 7 remplaçants.");
        }

        return seenPlayerIds;
    }

    @Transactional(readOnly = true)
    public List<MatchParticipantResponse> getParticipants(Integer matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new MatchNotFoundException();
        }

        return matchParticipantRepository.findAllByMatch_MatchId(matchId).stream()
                .sorted(PARTICIPANT_ORDER)
                .map(MatchParticipantService::toResponse)
                .toList();
    }

    @Transactional
    public List<MatchParticipantResponse> replaceParticipants(Integer matchId,
                                                              List<MatchParticipantRequest> requests) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new MatchStatusConflictException("Seule la feuille de match d'un match planifié peut être modifiée.");
        }

        Set<Integer> playerIds = validateLineup(requests);

        List<Player> players = playerRepository.findAllByPlayerIdInAndDeletedFalse(playerIds);
        if (players.size() != playerIds.size()) {
            throw new PlayerNotFoundException("Un ou plusieurs joueurs n'existent pas.");
        }

        boolean hasUnavailablePlayer = players.stream()
                .anyMatch(player -> player.getStatus() != PlayerStatus.ACTIVE);
        if (hasUnavailablePlayer) {
            throw new PlayerNotAvailableException();
        }

        Map<Integer, Player> playersById = players.stream()
                .collect(Collectors.toMap(Player::getPlayerId, Function.identity()));

        matchParticipantRepository.deleteAllByMatch_MatchId(matchId);
        matchParticipantRepository.flush();

        List<MatchParticipant> participants = requests.stream()
                .map(request -> MatchParticipant.builder()
                        .match(match)
                        .player(playersById.get(request.getPlayerId()))
                        .role(request.getRole())
                        .position(request.getPosition())
                        .build())
                .toList();

        List<MatchParticipant> savedParticipants = matchParticipantRepository.saveAll(participants);

        return savedParticipants.stream()
                .sorted(PARTICIPANT_ORDER)
                .map(MatchParticipantService::toResponse)
                .toList();
    }
}
