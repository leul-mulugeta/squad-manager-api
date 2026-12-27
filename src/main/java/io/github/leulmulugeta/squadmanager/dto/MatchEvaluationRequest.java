package io.github.leulmulugeta.squadmanager.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MatchEvaluationRequest {

    @NotNull(message = "L'identifiant du joueur est obligatoire.")
    @Min(value = 1, message = "L'identifiant du joueur doit être un entier positif.")
    private Integer playerId;

    @NotNull(message = "La note est obligatoire.")
    @Min(value = 1, message = "La note doit être comprise entre 1 et 5.")
    @Max(value = 5, message = "La note doit être comprise entre 1 et 5.")
    private Integer rating;
}
