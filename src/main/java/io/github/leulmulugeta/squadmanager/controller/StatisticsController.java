package io.github.leulmulugeta.squadmanager.controller;

import io.github.leulmulugeta.squadmanager.dto.PlayerStatisticsResponse;
import io.github.leulmulugeta.squadmanager.dto.TeamStatisticsResponse;
import io.github.leulmulugeta.squadmanager.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/team")
    public ResponseEntity<TeamStatisticsResponse> getTeamStatistics() {
        return ResponseEntity.ok(statisticsService.getTeamStatistics());
    }

    @GetMapping("/players")
    public ResponseEntity<List<PlayerStatisticsResponse>> getAllPlayersStatistics() {
        return ResponseEntity.ok(statisticsService.getAllPlayersStatistics());
    }
}
