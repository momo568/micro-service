package org.medicarnet.animal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Sans prochaineEcheance, elle est calculee avec le calendrier vaccinal de l'espece s'il connait le vaccin. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VaccinationRequest {

    @NotBlank(message = "le vaccin est obligatoire")
    private String vaccin;

    @NotNull(message = "la date est obligatoire")
    @PastOrPresent(message = "la date de vaccination ne peut pas etre future")
    private LocalDate date;
    private String lot;
    private LocalDate prochaineEcheance;

    /** Facultatif pour un docteur connecte : son numero vient de l'en-tete X-Veterinaire-Id. */
    private Long veterinaireId;
}
