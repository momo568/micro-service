package org.medicarnet.animal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsultationRequest {

    @NotNull(message = "la date est obligatoire")
    @PastOrPresent(message = "la date de consultation ne peut pas etre future")
    private LocalDate date;

    @NotBlank(message = "le motif est obligatoire")
    @Size(max = 255)
    private String motif;

    @Size(max = 2000)
    private String diagnostic;

    @Size(max = 2000)
    private String traitement;

    /** Facultatif pour un docteur connecte : son numero vient de l'en-tete X-Veterinaire-Id. */
    private Long veterinaireId;
}
