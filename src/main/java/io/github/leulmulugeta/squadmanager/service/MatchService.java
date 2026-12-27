package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.CreateMatchRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchResponse;
import io.github.leulmulugeta.squadmanager.dto.UpdateMatchRequest;
import io.github.leulmulugeta.squadmanager.dto.UpdateMatchResultRequest;
import io.github.leulmulugeta.squadmanager.exception.*;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import io.github.leulmulugeta.squadmanager.repository.MatchParticipantRepository;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final MatchParticipantRepository matchParticipantRepository;

    private static MatchResponse toResponse(Match match) {
        return MatchResponse.builder()
                .matchId(match.getMatchId())
                .kickoffAt(match.getKickoffAt())
                .location(match.getLocation())
                .address(match.getAddress())
                .opponentName(match.getOpponentName())
                .status(match.getStatus())
                .teamScore(match.getTeamScore())
                .opponentScore(match.getOpponentScore())
                .build();
    }

    @Transactional
    public MatchResponse createMatch(CreateMatchRequest request) {
        Match match = Match.builder()
                .kickoffAt(request.getKickoffAt())
                .location(request.getLocation())
                .address(request.getAddress())
                .opponentName(request.getOpponentName())
                .build();

        Match savedMatch = matchRepository.save(match);
        return MatchService.toResponse(savedMatch);
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getAllMatches() {
        List<Match> matches = matchRepository.findAllByOrderByKickoffAtDesc();

        return matches.stream()
                .map(MatchService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchResponse getMatch(Integer matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        return MatchService.toResponse(match);
    }

    @Transactional
    public MatchResponse updateMatch(Integer matchId, UpdateMatchRequest request) {
        if (!request.hasChanges()) {
            throw new EmptyUpdateException();
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new MatchStatusConflictException("Seul un match planifié peut être modifié.");
        }

        if (request.getKickoffAt() != null) {
            match.setKickoffAt(request.getKickoffAt());
        }

        if (request.getLocation() != null) {
            match.setLocation(request.getLocation());
        }

        if (request.getAddress() != null) {
            match.setAddress(request.getAddress());
        }

        if (request.getOpponentName() != null) {
            match.setOpponentName(request.getOpponentName());
        }

        Match savedMatch = matchRepository.save(match);
        return MatchService.toResponse(savedMatch);
    }

    @Transactional
    public void deleteMatch(Integer matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        if (match.getStatus() == MatchStatus.PLAYED) {
            throw new MatchStatusConflictException("Impossible de supprimer un match déjà joué.");
        }

        matchParticipantRepository.deleteAllByMatch_MatchId(matchId);
        matchParticipantRepository.flush();
        matchRepository.delete(match);
    }

    @Transactional
    public MatchResponse cancelMatch(Integer matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new MatchStatusConflictException("Seul un match planifié peut être annulé.");
        }

        match.setStatus(MatchStatus.CANCELLED);
        Match savedMatch = matchRepository.save(match);
        return MatchService.toResponse(savedMatch);
    }

    @Transactional
    public MatchResponse updateMatchResult(Integer matchId, UpdateMatchResultRequest request) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(MatchNotFoundException::new);

        if (match.getStatus() == MatchStatus.CANCELLED) {
            throw new MatchStatusConflictException("Impossible d'enregistrer le résultat d'un match annulé.");
        }

        if (match.getKickoffAt().isAfter(LocalDateTime.now())) {
            throw new MatchNotStartedException();
        }

        if (!matchParticipantRepository.existsByMatch_MatchId(matchId)) {
            throw new MatchLineupRequiredException();
        }

        match.setTeamScore(request.getTeamScore());
        match.setOpponentScore(request.getOpponentScore());
        match.setStatus(MatchStatus.PLAYED);

        Match savedMatch = matchRepository.save(match);
        return MatchService.toResponse(savedMatch);
    }
}
