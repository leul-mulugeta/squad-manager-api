package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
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
public class CreatePlayerRequest {

    @NotNull(message = "Le numéro de licence est obligatoire.")
    @Min(value = 1, message = "Le numéro de licence doit être un entier positif.")
    private Integer licenseNumber;

    @NotBlank(message = "Le prenom est obligatoire.")
    @Size(min = 2, max = 50, message = "Le prenom doit être entre 2 et 50 caractères.")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(min = 2, max = 50, message = "Le nom doit être entre 2 et 50 caractères.")
    private String lastName;

    @NotNull(message = "La date de naissance est obligatoire.")
    @Past(message = "La date de naissance doit être dans le passé.")
    @ValidPlayerAge
    private LocalDate birthDate;

    @NotNull(message = "La taille est obligatoire.")
    @Min(value = 100, message = "La taille doit être comprise entre 100 et 250 cm.")
    @Max(value = 250, message = "La taille doit être comprise entre 100 et 250 cm.")
    private Integer height;

    @NotNull(message = "Le poids est obligatoire.")
    @Min(value = 20, message = "Le poids doit être compris entre 20 et 100 Kg.")
    @Max(value = 100, message = "Le poids doit être compris entre 20 et 100 Kg.")
    @Digits(integer = 3, fraction = 1, message = "Le poids doit avoir au maximum une décimale.")
    private BigDecimal weight;

    @NotNull(message = "Le statut du joueur est absent ou invalide.")
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private PlayerStatus playerStatus;

    @NotNull(message = "Le poste du joueur est absent ou invalide.")
    @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
    private PlayerPosition playerPosition;

    public void setFirstName(String firstName) {
        this.firstName = firstName == null ? null : firstName.strip();
    }

    public void setLastName(String lastName) {
        this.lastName = lastName == null ? null : lastName.strip();
    }
}
