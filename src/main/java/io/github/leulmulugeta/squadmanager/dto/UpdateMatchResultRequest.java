package io.github.leulmulugeta.squadmanager.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateMatchResultRequest {

    @NotNull(message = "Le score de l'équipe est obligatoire.")
    @Min(value = 0, message = "Le score de l'équipe doit être supérieur ou égal à 0.")
    private Integer teamScore;

    @NotNull(message = "Le score de l'équipe adverse est obligatoire.")
    @Min(value = 0, message = "Le score de l'équipe adverse doit être supérieur ou égal à 0.")
    private Integer opponentScore;
}
