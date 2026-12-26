package org.medicarnet.rendezvous.clients; // a adapter au package de ms-rendezvous

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

/** Pour Mohamed Amine : type de retour de AnimalClient.historique(id), GET /api/animaux/{id}/historique. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueAnimal {

    private Animal animal;
    private List<Vaccination> vaccinations;
    private List<Consultation> consultations;
    private List<Allergie> allergies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Animal {
        private Long id;
        private String nom;
        private String espece;
        private String race;
        private String sexe;
        private LocalDate dateNaissance;
        private String identification;
        private Double poids;
        private Long proprietaireId;
        private String statut;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Vaccination {
        private Long id;
        private String vaccin;
        private LocalDate date;
        private String lot;
        private LocalDate prochaineEcheance;
        private Long veterinaireId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Consultation {
        private Long id;
        private LocalDate date;
        private String motif;
        private String diagnostic;
        private String traitement;
        private Long veterinaireId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Allergie {
        private Long id;
        private String libelle;
    }
}
