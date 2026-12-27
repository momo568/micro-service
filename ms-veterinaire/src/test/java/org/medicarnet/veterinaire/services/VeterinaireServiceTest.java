package org.medicarnet.veterinaire.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.medicarnet.veterinaire.dto.AbsenceRequest;
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;
import org.medicarnet.veterinaire.dto.HoraireRequest;
import org.medicarnet.veterinaire.entities.Absence;
import org.medicarnet.veterinaire.entities.Horaire;
import org.medicarnet.veterinaire.entities.Veterinaire;
import org.medicarnet.veterinaire.exceptions.ConflitException;
import org.medicarnet.veterinaire.exceptions.DonneeInvalideException;
import org.medicarnet.veterinaire.exceptions.RessourceIntrouvableException;
import org.medicarnet.veterinaire.repositories.AbsenceRepository;
import org.medicarnet.veterinaire.repositories.HoraireRepository;
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Regles metier de ms-veterinaire. Les repositories sont simules : aucune base n'est necessaire. */
class VeterinaireServiceTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 14);

    private final VeterinaireRepository veterinaires = mock(VeterinaireRepository.class);
    private final HoraireRepository horaires = mock(HoraireRepository.class);
    private final AbsenceRepository absences = mock(AbsenceRepository.class);
    private final VeterinaireService service = new VeterinaireService(veterinaires, horaires, absences);
    private Veterinaire veto;

    @BeforeEach
    void preparer() {
        ReflectionTestUtils.setField(service, "dureeCreneau", 30);
        veto = new Veterinaire();
        veto.setId(1L);
        veto.setNom("Ben Salah");
        veto.setActif(true);
        when(veterinaires.findById(1L)).thenReturn(Optional.of(veto));
        when(veterinaires.save(any())).thenAnswer(i -> i.getArgument(0));
        when(horaires.save(any())).thenAnswer(i -> i.getArgument(0));
        when(absences.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private Horaire horaire(long id, DayOfWeek jour, int debut, int fin) {
        return new Horaire(id, jour, LocalTime.of(debut, 0), LocalTime.of(fin, 0), veto);
    }

    private void lundiDe9hA12h() {
        when(horaires.findByVeterinaireIdAndJourOrderByDebutAsc(1L, DayOfWeek.MONDAY))
                .thenReturn(List.of(horaire(10, DayOfWeek.MONDAY, 9, 12)));
    }

    @Test
    void troisHeuresDonnentSixCreneauxDe30Minutes() {
        lundiDe9hA12h();
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI);
        assertEquals(6, r.getCreneaux().size());
        assertEquals(LUNDI.atTime(9, 0), r.getCreneaux().get(0).getDebut());
        assertEquals(LUNDI.atTime(12, 0), r.getCreneaux().get(5).getFin());
    }

    @Test
    void uneAbsenceRetireLesCreneauxQuElleTouche() {
        lundiDe9hA12h();
        when(absences.findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(eq(1L), any(), any()))
                .thenReturn(List.of(new Absence(1L, LUNDI.atTime(9, 15), LUNDI.atTime(10, 0), "Conge", veto)));
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI);
        assertEquals(4, r.getCreneaux().size());
        assertEquals(LUNDI.atTime(10, 0), r.getCreneaux().get(0).getDebut());
    }

    @Test
    void jourNonTravailleDonneUneListeVideEtUnMessage() {
        DisponibilitesResponse r = service.disponibilites(1L, LUNDI.plusDays(6));
        assertTrue(r.getCreneaux().isEmpty());
        assertEquals("Aucune disponibilite pour cette date", r.getMessage());
    }

    @Test
    void unVeterinaireDesactiveNaPlusDeCreneaux() {
        lundiDe9hA12h();
        assertFalse(service.changerActif(1L, false).isActif());
        assertTrue(service.disponibilites(1L, LUNDI).getCreneaux().isEmpty());
    }

    @Test
    void veterinaireInconnu() {
        assertThrows(RessourceIntrouvableException.class, () -> service.disponibilites(99L, LUNDI));
    }

    @Test
    void lesHorairesSontTriesDuLundiAuDimanche() {
        when(horaires.findByVeterinaireId(1L)).thenReturn(List.of(horaire(1, DayOfWeek.FRIDAY, 9, 12),
                horaire(2, DayOfWeek.MONDAY, 14, 18), horaire(3, DayOfWeek.MONDAY, 9, 12)));
        assertEquals(List.of(3L, 2L, 1L), service.horaires(1L).stream().map(Horaire::getId).toList());
    }

    @Test
    void unHoraireQuiChevaucheEstRefuse() {
        lundiDe9hA12h();
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0));
        assertThrows(ConflitException.class, () -> service.ajouterHoraire(1L, req));
    }

    @Test
    void deuxHorairesQuiSeSuiventSontAcceptes() {
        lundiDe9hA12h();
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0));
        assertEquals(LocalTime.of(12, 0), service.ajouterHoraire(1L, req).getDebut());
    }

    @Test
    void unHorairePeutEtreModifieSansConflitAvecLuiMeme() {
        lundiDe9hA12h();
        when(horaires.findByIdAndVeterinaireId(10L, 1L)).thenReturn(Optional.of(horaire(10, DayOfWeek.MONDAY, 9, 12)));
        HoraireRequest req = new HoraireRequest(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(13, 0));
        assertEquals(LocalTime.of(13, 0), service.modifierHoraire(1L, 10L, req).getFin());
    }

    @Test
    void uneAbsencePeutEtreModifieePuisSupprimee() {
        Absence a = new Absence(5L, LUNDI.atTime(9, 0), LUNDI.atTime(10, 0), "Conge", veto);
        when(absences.findByIdAndVeterinaireId(5L, 1L)).thenReturn(Optional.of(a));
        LocalDateTime fin = LUNDI.atTime(11, 0);
        assertEquals(fin, service.modifierAbsence(1L, 5L, new AbsenceRequest(a.getDebut(), fin, "Conge")).getFin());
        service.supprimerAbsence(1L, 5L);
        verify(absences).delete(a);
    }

    @Test
    void labsenceDunAutreVeterinaireEstIntrouvable() {
        assertThrows(RessourceIntrouvableException.class, () -> service.supprimerAbsence(1L, 77L));
    }

    @Test
    void uneAbsenceDoitFinirApresSonDebut() {
        AbsenceRequest req = new AbsenceRequest(LUNDI.atTime(10, 0), LUNDI.atTime(9, 0), "Erreur");
        assertThrows(DonneeInvalideException.class, () -> service.ajouterAbsence(1L, req));
    }
}
