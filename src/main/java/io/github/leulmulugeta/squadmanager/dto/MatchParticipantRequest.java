package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.leulmulugeta.squadmanager.model.enums.ParticipationRole;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MatchParticipantRequest {

    @NotNull(message = "L'identifiant du joueur est obligatoire.")
    @Min(value = 1, message = "L'identifiant du joueur doit être un entier positif.")
    private Integer playerId;

    @NotNull(message = "Le rôle du joueur est absent ou invalide.")
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private ParticipationRole role;

    @NotNull(message = "Le poste du joueur est absent ou invalide.")
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private PlayerPosition position;
}
