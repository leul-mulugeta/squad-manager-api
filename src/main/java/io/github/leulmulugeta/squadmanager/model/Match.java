package io.github.leulmulugeta.squadmanager.model;

import io.github.leulmulugeta.squadmanager.model.enums.MatchLocation;
import io.github.leulmulugeta.squadmanager.model.enums.MatchStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "football_match")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Integer matchId;

    @Column(nullable = false)
    private LocalDateTime kickoffAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchLocation location;

    @Column(nullable = false, length = 100)
    private String address;

    @Column(nullable = false, length = 50)
    private String opponentName;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status = MatchStatus.SCHEDULED;

    private Integer teamScore;
    private Integer opponentScore;
}
