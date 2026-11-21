package io.github.leulmulugeta.squadmanager.model;

import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_player_license_number",
                columnNames = "license_number"
        )
})
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Integer playerId;

    private Integer licenseNumber;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private Integer height;

    @Column(precision = 4, scale = 1)
    private BigDecimal weight;

    @Enumerated(EnumType.STRING)
    private PlayerStatus playerStatus;

    @Enumerated(EnumType.STRING)
    private PlayerPosition playerPosition;

    @Builder.Default
    private boolean active = true;
}
