package org.medicarnet.veterinaire.services;  // le dossier où se trouve cette classe

import org.junit.jupiter.api.BeforeEach;  // code lancé avant chaque test
import org.junit.jupiter.api.Test;  // indique une méthode de test
import org.medicarnet.veterinaire.dto.AbsenceRequest;  // DTO : demande pour une absence
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;  // DTO : la réponse avec les créneaux
import org.medicarnet.veterinaire.dto.HoraireRequest;  // DTO : demande pour un horaire
import org.medicarnet.veterinaire.entities.Absence;  // la table des absences
import org.medicarnet.veterinaire.entities.Horaire;  // la table des horaires
import org.medicarnet.veterinaire.entities.Veterinaire;  // la table des docteurs
import org.medicarnet.veterinaire.exceptions.ConflitException;  // erreur 409
import org.medicarnet.veterinaire.exceptions.DonneeInvalideException;  // erreur 400
import org.medicarnet.veterinaire.exceptions.RessourceIntrouvableException;  // erreur 404
import org.medicarnet.veterinaire.repositories.AbsenceRepository;  // cherche dans la table des absences
import org.medicarnet.veterinaire.repositories.HoraireRepository;  // cherche dans la table des horaires
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;  // cherche dans la table des docteurs
import org.springframework.test.util.ReflectionTestUtils;  // permet de remplir un champ privé dans un test

import java.time.DayOfWeek;  // un jour de la semaine : MONDAY, TUESDAY...
import java.time.LocalDate;  // une date : 28/12/2026
import java.time.LocalDateTime;  // une date + une heure
import java.time.LocalTime;  // une heure seule : 09:00
import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

import static org.junit.jupiter.api.Assertions.*;  // assertEquals, assertThrows... : vérifient un résultat
import static org.mockito.ArgumentMatchers.any;  // "n'importe quelle valeur"
import static org.mockito.ArgumentMatchers.eq;  // "exactement cette valeur"
import static org.mockito.Mockito.*;  // crée de faux objets (mock) pour tester sans base

// ------------------------------------------------------------
// RÔLE  : vérifier automatiquement que les règles marchent.
// IMAGE : un professeur qui corrige un exercice : résultat attendu = résultat obtenu ?
// ------------------------------------------------------------
/** Regles metier de ms-veterinaire. Les repositories sont simules : aucune base n'est necessaire. */
class VeterinaireServiceTest {  // teste les règles du service

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 14);  // un lundi, utilisé dans les tests

    private final VeterinaireRepository veterinaires = mock(VeterinaireRepository.class);  // mock = faux repository, sans vraie base
    private final HoraireRepository horaires = mock(HoraireRepository.class);  // faux repository
    private final AbsenceRepository absences = mock(AbsenceRepository.class);  // faux repository
    private final VeterinaireService service = new VeterinaireService(veterinaires, horaires, absences);  // le vrai service à tester
    private Veterinaire veto;  // le docteur utilisé dans les tests

    // AVANT chaque test : un docteur (numéro 1) et de faux repositories.
    @BeforeEach  // lancé avant chaque test
    void preparer() {  // prépare chaque test
        ReflectionTestUtils.setField(service, "dureeCreneau", 30);  // met la durée à 30 (pas de Config Server ici)
        veto = new Veterinaire();  // un docteur vide
        veto.setId(1L);  // son numéro ; 1L = 1 de type Long
        veto.setNom("Ben Salah");  // son nom
        veto.setActif(true);  // il travaille
        when(veterinaires.findById(1L)).thenReturn(Optional.of(veto));  // QUAND on cherche le 1, ALORS on répond veto
        when(veterinaires.save(any())).thenAnswer(i -> i.getArgument(0));  // save renvoie ce qu'on lui donne
        when(horaires.save(any())).thenAnswer(i -> i.getArgument(0));  // pareil
        when(absences.save(any())).thenAnswer(i -> i.getArgument(0));  // pareil
    }

    private Horaire horaire(long id, DayOfWeek jour, int debut, int fin) {  // aide : fabrique un horaire
        return new Horaire(id, jour, LocalTime.of(debut, 0), LocalTime.of(fin, 0), veto);  // ex : 9 -> 09:00
    }

    private void lundiDe9hA12h() {  // aide : le docteur travaille lundi 09:00-12:00
        when(horaires.findByVeterinaireIdAndJourOrderByDebutAsc(1L, DayOfWeek.MONDAY))  // QUAND on cherche ses horaires du lundi
                .thenReturn(List.of(horaire(10, DayOfWeek.MONDAY, 9, 12)));  // ALORS on répond 09:00-12:00
    }

    // TEST : 09:00-12:00 = 3 heures -> 6 créneaux
    @Test  // c'est un test
    void troisHeuresDonnentSixCreneauxDe30Minutes() {  // 3 heures = 6 créneaux
        lundiDe9hA12h();  // prépare l'horaire du lundi
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI);  // demande les créneaux du lundi
        assertEquals(6, r.getCreneaux().size());  // attendu : 6 créneaux
        assertEquals(LUNDI.atTime(9, 0), r.getCreneaux().get(0).getDebut());  // le 1er commence à 09:00 (on compte depuis 0)
        assertEquals(LUNDI.atTime(12, 0), r.getCreneaux().get(5).getFin());  // le 6e finit à 12:00
    }

    // TEST : absent de 09:15 à 10:00 -> 2 créneaux perdus, il en reste 4
    @Test  // c'est un test
    void uneAbsenceRetireLesCreneauxQuElleTouche() {  // une absence enlève des créneaux
        lundiDe9hA12h();  // prépare l'horaire du lundi
        when(absences.findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(eq(1L), any(), any()))  // QUAND on cherche ses absences
                // ALORS : absent de 09:15 à 10:00
                .thenReturn(List.of(new Absence(1L, LUNDI.atTime(9, 15), LUNDI.atTime(10, 0), "Conge", veto)));
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI);  // demande les créneaux du lundi
        assertEquals(4, r.getCreneaux().size());  // 6 - 2 = 4 créneaux
        assertEquals(LUNDI.atTime(10, 0), r.getCreneaux().get(0).getDebut());  // le 1er libre est à 10:00
    }

    // TEST : dimanche -> aucun créneau et un message clair
    @Test  // c'est un test
    void jourNonTravailleDonneUneListeVideEtUnMessage() {  // un dimanche
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI.plusDays(6));  // lundi + 6 jours = dimanche
        assertTrue(r.getCreneaux().isEmpty());  // aucun créneau
        assertEquals("Aucune disponibilite pour cette date", r.getMessage());  // avec le bon message
    }

    // TEST : docteur désactivé -> aucun créneau
    @Test  // c'est un test
    void unVeterinaireDesactiveNaPlusDeCreneaux() {  // un docteur désactivé
        lundiDe9hA12h();  // prépare l'horaire du lundi
        assertFalse(service.changerActif(1L, false).isActif());  // il n'est plus actif
        assertTrue(service.disponibilites(1L, LUNDI).getCreneaux().isEmpty());  // donc aucun créneau
    }

    // TEST : docteur 99 -> erreur 404
    @Test  // c'est un test
    void veterinaireInconnu() {  // un docteur qui n'existe pas
        assertThrows(RessourceIntrouvableException.class, () -> service.disponibilites(99L, LUNDI));  // erreur 404 attendue
    }

    // TEST : vendredi, lundi, lundi -> lundi matin, lundi après-midi, vendredi
    @Test  // c'est un test
    void lesHorairesSontTriesDuLundiAuDimanche() {  // le tri par jour
        when(horaires.findByVeterinaireId(1L)).thenReturn(List.of(horaire(1, DayOfWeek.FRIDAY, 9, 12),  // 3 horaires dans le désordre
                horaire(2, DayOfWeek.MONDAY, 14, 18), horaire(3, DayOfWeek.MONDAY, 9, 12)));  // (suite)
        // attendu : lundi matin, lundi après-midi, vendredi
        assertEquals(List.of(3L, 2L, 1L), service.horaires(1L).stream().map(Horaire::getId).toList());
    }

    // TEST : 09-12 et 11-13 se mélangent -> refusé
    @Test  // c'est un test
    void unHoraireQuiChevaucheEstRefuse() {  // deux horaires qui se mélangent
        lundiDe9hA12h();  // prépare l'horaire du lundi
        // 11:00-13:00, mélangé avec 09:00-12:00
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0));
        assertThrows(ConflitException.class, () -> service.ajouterHoraire(1L, req));  // erreur 409 attendue
    }

    // TEST : 09-12 puis 12-13 -> accepté
    @Test  // c'est un test
    void deuxHorairesQuiSeSuiventSontAcceptes() {  // l'un finit quand l'autre commence
        lundiDe9hA12h();  // prépare l'horaire du lundi
        // 12:00-13:00, juste après
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0));
        assertEquals(LocalTime.of(12, 0), service.ajouterHoraire(1L, req).getDebut());  // accepté
    }

    // TEST : 09-12 devient 10-13 -> accepté (on ignore l'ancien)
    @Test  // c'est un test
    void unHorairePeutEtreModifieSansConflitAvecLuiMeme() {  // modifier un horaire
        lundiDe9hA12h();  // prépare l'horaire du lundi
        // l'horaire 10 existe
        when(horaires.findByIdAndVeterinaireId(10L, 1L)).thenReturn(Optional.of(horaire(10, DayOfWeek.MONDAY, 9, 12)));
        // nouvelle version : 10:00-13:00
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(13, 0));
        assertEquals(LocalTime.of(13, 0), service.modifierHoraire(1L, 10L, req).getFin());  // accepté : finit à 13:00
    }

    // TEST : on change la fin d'une absence, puis on la supprime
    @Test  // c'est un test
    void uneAbsencePeutEtreModifieePuisSupprimee() {  // modifier puis supprimer une absence
        Absence a = new Absence(5L, LUNDI.atTime(9, 0), LUNDI.atTime(10, 0), "Conge", veto);  // une absence de 09:00 à 10:00
        when(absences.findByIdAndVeterinaireId(5L, 1L)).thenReturn(Optional.of(a));  // l'absence 5 existe
        LocalDateTime fin = LUNDI.atTime(11, 0);  // nouvelle fin : 11:00
        // la fin a bien changé
        assertEquals(fin, service.modifierAbsence(1L, 5L, new AbsenceRequest(a.getDebut(), fin, "Conge")).getFin());
        service.supprimerAbsence(1L, 5L);  // on la supprime
        verify(absences).delete(a);  // vérifie que delete a été appelé
    }

    // TEST : une absence qui n'est pas à lui -> erreur 404
    @Test  // c'est un test
    void labsenceDunAutreVeterinaireEstIntrouvable() {  // l'absence d'un autre docteur
        assertThrows(RessourceIntrouvableException.class, () -> service.supprimerAbsence(1L, 77L));  // erreur 404 attendue
    }

    // TEST : de 10:00 à 09:00 -> à l'envers, erreur 400
    @Test  // c'est un test
    void uneAbsenceDoitFinirApresSonDebut() {  // des dates à l'envers
        // commence à 10:00 et finit à 09:00 !
        AbsenceRequest req = new AbsenceRequest(LUNDI.atTime(10, 0), LUNDI.atTime(9, 0), "Erreur");
        assertThrows(DonneeInvalideException.class, () -> service.ajouterAbsence(1L, req));  // erreur 400 attendue
    }
}
