package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.leulmulugeta.squadmanager.model.enums.MatchLocation;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class CreateMatchRequest {

    @NotNull(message = "La date et l'heure du match sont obligatoires.")
    @Future(message = "Un match ne peut pas être planifié dans le passé.")
    private LocalDateTime kickoffAt;

    @NotNull(message = "Le lieu est absent ou invalide.")
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private MatchLocation location;

    @NotBlank(message = "L'adresse est obligatoire.")
    @Size(min = 2, max = 100, message = "L'adresse doit être entre 2 et 100 caractères.")
    private String address;

    @NotBlank(message = "Le nom de l'équipe adverse est obligatoire.")
    @Size(min = 2, max = 50, message = "Le nom de l'équipe adverse doit être entre 2 et 50 caractères.")
    private String opponentName;

    public void setAddress(String address) {
        this.address = address == null ? null : address.strip();
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName == null ? null : opponentName.strip();
    }
}
