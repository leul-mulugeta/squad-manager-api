package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.github.leulmulugeta.squadmanager.dto.validation.ValidPlayerAge;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
public class UpdatePlayerRequest {

    // Un null explicite est refusé.
    @JsonSetter(nulls = Nulls.FAIL)
    @Min(value = 1, message = "Le numéro de licence doit être un entier positif.")
    private Integer licenseNumber;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 50, message = "Le prenom doit être entre 2 et 50 caractères.")
    private String firstName;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 50, message = "Le nom doit être entre 2 et 50 caractères.")
    private String lastName;

    @JsonSetter(nulls = Nulls.FAIL)
    @Past(message = "La date de naissance doit être dans le passé.")
    @ValidPlayerAge
    private LocalDate birthDate;

    @JsonSetter(nulls = Nulls.FAIL)
    @Min(value = 100, message = "La taille doit être comprise entre 100 et 250 cm.")
    @Max(value = 250, message = "La taille doit être comprise entre 100 et 250 cm.")
    private Integer height;

    @JsonSetter(nulls = Nulls.FAIL)
    @Min(value = 20, message = "Le poids doit être compris entre 20 et 100 Kg.")
    @Max(value = 100, message = "Le poids doit être compris entre 20 et 100 Kg.")
    @Digits(integer = 3, fraction = 1, message = "Le poids doit avoir au maximum une décimale.")
    private BigDecimal weight;

    @JsonSetter(nulls = Nulls.FAIL)
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private PlayerStatus playerStatus;

    @JsonSetter(nulls = Nulls.FAIL)
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private PlayerPosition playerPosition;

    public void setFirstName(String firstName) {
        this.firstName = firstName == null ? null : firstName.strip();
    }

    public void setLastName(String lastName) {
        this.lastName = lastName == null ? null : lastName.strip();
    }

    public boolean hasChanges() {
        return licenseNumber != null || firstName != null || lastName != null || birthDate != null
                || height != null || weight != null || playerStatus != null || playerPosition != null;
    }
}
