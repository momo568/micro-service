package org.medicarnet.animal.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Vaccination;

import java.time.LocalDate;

/** Message publie sur le topic vaccin-effectue (guide d'integration, partie 4). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VaccinEffectue {

    private String idEvenement;
    private Long animalId;
    private Long proprietaireId;
    private String vaccin;
    private LocalDate dateVaccination;
    private LocalDate prochaineEcheance;
    private Long veterinaireId;

    public static VaccinEffectue de(Vaccination v) {
        return new VaccinEffectue(v.getIdEvenement(), v.getAnimal().getId(), v.getAnimal().getProprietaireId(),
                v.getVaccin(), v.getDate(), v.getProchaineEcheance(), v.getVeterinaireId());
    }
}
