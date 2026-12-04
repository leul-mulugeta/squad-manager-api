package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.github.leulmulugeta.squadmanager.model.enums.MatchLocation;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class UpdateMatchRequest {

    // Un null explicite est refusé.
    @JsonSetter(nulls = Nulls.FAIL)
    @Future(message = "Un match ne peut pas être planifié dans le passé.")
    private LocalDateTime kickoffAt;

    @JsonSetter(nulls = Nulls.FAIL)
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private MatchLocation location;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 100, message = "L'adresse doit être entre 2 et 100 caractères.")
    private String address;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 50, message = "Le nom de l'équipe adverse doit être entre 2 et 50 caractères.")
    private String opponentName;

    public void setAddress(String address) {
        this.address = address == null ? null : address.strip();
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName == null ? null : opponentName.strip();
    }

    public boolean hasChanges() {
        return kickoffAt != null || location != null || address != null || opponentName != null;
    }
}
