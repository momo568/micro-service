package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Contrat lu par ms-rendezvous en Feign (guide d'integration, partie 3.3). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueResponse {

    private AnimalResponse animal;
    private List<VaccinationResponse> vaccinations;
    private List<ConsultationResponse> consultations;
    private List<AllergieResponse> allergies;
}
