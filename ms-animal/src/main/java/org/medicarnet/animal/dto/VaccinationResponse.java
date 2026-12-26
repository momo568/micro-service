package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Vaccination;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VaccinationResponse {

    private Long id;
    private String vaccin;
    private LocalDate date;
    private String lot;
    private LocalDate prochaineEcheance;
    private Long veterinaireId;

    public static VaccinationResponse de(Vaccination v) {
        return new VaccinationResponse(v.getId(), v.getVaccin(), v.getDate(), v.getLot(),
                v.getProchaineEcheance(), v.getVeterinaireId());
    }
}
