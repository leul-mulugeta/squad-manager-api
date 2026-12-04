package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.CreateMatchRequest;
import io.github.leulmulugeta.squadmanager.dto.MatchResponse;
import io.github.leulmulugeta.squadmanager.model.Match;
import io.github.leulmulugeta.squadmanager.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;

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
}
