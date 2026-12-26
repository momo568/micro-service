package org.medicarnet.animal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Espece;
import org.medicarnet.animal.entities.Sexe;

import java.time.LocalDate;

/** proprietaireId est facultatif pour un PROPRIETAIRE connecte : son identifiant vient du jeton. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnimalRequest {

    @NotBlank(message = "le nom est obligatoire")
    private String nom;

    @NotNull(message = "l'espece est obligatoire")
    private Espece espece;
    private String race;
    private Sexe sexe;

    @PastOrPresent(message = "la date de naissance ne peut pas etre future")
    private LocalDate dateNaissance;
    private String identification;

    @Positive(message = "le poids doit etre positif")
    private Double poids;
    private Long proprietaireId;
}
