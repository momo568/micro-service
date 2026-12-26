package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Animal;
import org.medicarnet.animal.entities.Espece;
import org.medicarnet.animal.entities.Sexe;
import org.medicarnet.animal.entities.StatutAnimal;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnimalResponse {

    private Long id;
    private String nom;
    private Espece espece;
    private String race;
    private Sexe sexe;
    private LocalDate dateNaissance;
    private String identification;
    private Double poids;
    private Long proprietaireId;
    private StatutAnimal statut;

    public static AnimalResponse de(Animal a) {
        return new AnimalResponse(a.getId(), a.getNom(), a.getEspece(), a.getRace(), a.getSexe(),
                a.getDateNaissance(), a.getIdentification(), a.getPoids(), a.getProprietaireId(), a.getStatut());
    }
}
