package org.medicarnet.veterinaire.services;

import lombok.RequiredArgsConstructor;
import org.medicarnet.veterinaire.dto.AbsenceRequest;
import org.medicarnet.veterinaire.dto.Creneau;
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;
import org.medicarnet.veterinaire.dto.HoraireRequest;
import org.medicarnet.veterinaire.dto.VeterinaireRequest;
import org.medicarnet.veterinaire.entities.Absence;
import org.medicarnet.veterinaire.entities.Horaire;
import org.medicarnet.veterinaire.entities.Veterinaire;
import org.medicarnet.veterinaire.exceptions.ConflitException;
import org.medicarnet.veterinaire.exceptions.DonneeInvalideException;
import org.medicarnet.veterinaire.exceptions.RessourceIntrouvableException;
import org.medicarnet.veterinaire.repositories.AbsenceRepository;
import org.medicarnet.veterinaire.repositories.HoraireRepository;
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VeterinaireService {

    private final VeterinaireRepository veterinaireRepository;
    private final HoraireRepository horaireRepository;
    private final AbsenceRepository absenceRepository;

    /** Duree d'un creneau en minutes, lue dans le Config Server (30 par defaut) */
    @Value("${medicarnet.creneau.duree-minutes:30}")
    private int dureeCreneau;

    // ==================== VETERINAIRES ====================

    public List<Veterinaire> rechercher(String specialite) {
        if (specialite == null || specialite.isBlank()) {
            return veterinaireRepository.findByActifTrue();
        }
        return veterinaireRepository.findByActifTrueAndSpecialiteIgnoreCase(specialite.trim());
    }

    public Veterinaire getById(Long id) {
        Optional<Veterinaire> resultat = veterinaireRepository.findById(id);
        if (resultat.isEmpty()) {
            throw new RessourceIntrouvableException("Veterinaire " + id + " introuvable");
        }
        return resultat.get();
    }

    @Transactional
    public Veterinaire creer(VeterinaireRequest req) {
        if (veterinaireRepository.existsByNumeroOrdre(req.getNumeroOrdre())) {
            throw new ConflitException("Un veterinaire avec le numero d'ordre " + req.getNumeroOrdre() + " existe deja");
        }

        Veterinaire v = new Veterinaire();
        v.setNom(req.getNom());
        v.setPrenom(req.getPrenom());
        v.setSpecialite(req.getSpecialite().trim().toUpperCase());
        v.setNumeroOrdre(req.getNumeroOrdre());
        v.setEmail(req.getEmail());
        v.setActif(true);
        v = veterinaireRepository.save(v);

        if (req.getHoraires() != null) {
            for (HoraireRequest h : req.getHoraires()) {
                ajouterHoraire(v.getId(), h);
            }
        }
        return v;
    }

    /** On desactive sans supprimer, car des rendez-vous peuvent utiliser cette fiche. */
    @Transactional
    public Veterinaire changerActif(Long id, boolean actif) {
        Veterinaire v = getById(id);
        v.setActif(actif);
        return veterinaireRepository.save(v);
    }

    // ==================== HORAIRES ====================

    public List<Horaire> horaires(Long veterinaireId) {
        getById(veterinaireId);
        List<Horaire> liste = new ArrayList<>(horaireRepository.findByVeterinaireId(veterinaireId));
        // Tri en Java : en base le jour est un texte, FRIDAY serait avant MONDAY
        liste.sort(Comparator.comparing(Horaire::getJour).thenComparing(Horaire::getDebut));
        return liste;
    }

    @Transactional
    public Horaire ajouterHoraire(Long veterinaireId, HoraireRequest req) {
        Veterinaire v = getById(veterinaireId);
        verifierHoraire(veterinaireId, req, null);

        Horaire h = new Horaire();
        h.setJour(req.getJour());
        h.setDebut(req.getDebut());
        h.setFin(req.getFin());
        h.setVeterinaire(v);
        return horaireRepository.save(h);
    }

    @Transactional
    public Horaire modifierHoraire(Long veterinaireId, Long horaireId, HoraireRequest req) {
        Horaire h = trouverHoraire(veterinaireId, horaireId);
        verifierHoraire(veterinaireId, req, horaireId);
        h.setJour(req.getJour());
        h.setDebut(req.getDebut());
        h.setFin(req.getFin());
        return horaireRepository.save(h);
    }

    @Transactional
    public void supprimerHoraire(Long veterinaireId, Long horaireId) {
        Horaire h = trouverHoraire(veterinaireId, horaireId);
        horaireRepository.delete(h);
    }

    /** 404 aussi si l'horaire appartient a un autre veterinaire. */
    private Horaire trouverHoraire(Long veterinaireId, Long horaireId) {
        Optional<Horaire> resultat = horaireRepository.findByIdAndVeterinaireId(horaireId, veterinaireId);
        if (resultat.isEmpty()) {
            throw new RessourceIntrouvableException(
                    "Horaire " + horaireId + " introuvable pour le veterinaire " + veterinaireId);
        }
        return resultat.get();
    }

    /** La fin doit etre apres le debut, et deux horaires du meme jour ne doivent pas se chevaucher. */
    private void verifierHoraire(Long veterinaireId, HoraireRequest req, Long horaireIgnore) {
        if (!req.getFin().isAfter(req.getDebut())) {
            throw new DonneeInvalideException("L'heure de fin doit etre apres l'heure de debut");
        }
        List<Horaire> horairesDuJour =
                horaireRepository.findByVeterinaireIdAndJourOrderByDebutAsc(veterinaireId, req.getJour());
        for (Horaire h : horairesDuJour) {
            if (h.getId().equals(horaireIgnore)) {
                continue; // c'est l'horaire qu'on est en train de modifier
            }
            if (h.getDebut().isBefore(req.getFin()) && h.getFin().isAfter(req.getDebut())) {
                throw new ConflitException("Cet horaire chevauche un autre horaire du meme jour");
            }
        }
    }

    // ==================== ABSENCES ====================

    public List<Absence> absences(Long veterinaireId) {
        getById(veterinaireId);
        return absenceRepository.findByVeterinaireIdOrderByDebutAsc(veterinaireId);
    }

    @Transactional
    public Absence ajouterAbsence(Long veterinaireId, AbsenceRequest req) {
        Veterinaire v = getById(veterinaireId);
        verifierAbsence(req);

        Absence a = new Absence();
        a.setDebut(req.getDebut());
        a.setFin(req.getFin());
        a.setMotif(req.getMotif());
        a.setVeterinaire(v);
        return absenceRepository.save(a);
    }

    @Transactional
    public Absence modifierAbsence(Long veterinaireId, Long absenceId, AbsenceRequest req) {
        Absence a = trouverAbsence(veterinaireId, absenceId);
        verifierAbsence(req);
        a.setDebut(req.getDebut());
        a.setFin(req.getFin());
        a.setMotif(req.getMotif());
        return absenceRepository.save(a);
    }

    @Transactional
    public void supprimerAbsence(Long veterinaireId, Long absenceId) {
        Absence a = trouverAbsence(veterinaireId, absenceId);
        absenceRepository.delete(a);
    }

    /** 404 aussi si l'absence appartient a un autre veterinaire. */
    private Absence trouverAbsence(Long veterinaireId, Long absenceId) {
        Optional<Absence> resultat = absenceRepository.findByIdAndVeterinaireId(absenceId, veterinaireId);
        if (resultat.isEmpty()) {
            throw new RessourceIntrouvableException(
                    "Absence " + absenceId + " introuvable pour le veterinaire " + veterinaireId);
        }
        return resultat.get();
    }

    private void verifierAbsence(AbsenceRequest req) {
        if (!req.getFin().isAfter(req.getDebut())) {
            throw new DonneeInvalideException("La fin de l'absence doit etre apres son debut");
        }
    }

    // ==================== CRENEAUX LIBRES ====================

    /**
     * Creneaux libres d'un jour = horaires de ce jour MOINS les absences.
     * Les rendez-vous deja pris ne sont pas connus ici : ms-rendezvous les controle a la reservation.
     */
    public DisponibilitesResponse disponibilites(Long veterinaireId, LocalDate date) {
        Veterinaire v = getById(veterinaireId);
        List<Creneau> creneaux = new ArrayList<>();

        if (!v.isActif()) {
            return new DisponibilitesResponse(veterinaireId, date, dureeCreneau, creneaux,
                    "Aucune disponibilite : veterinaire inactif");
        }

        // 1. Les absences qui touchent ce jour
        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        List<Absence> absences = absenceRepository
                .findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(veterinaireId, finJour, debutJour);

        // 2. Les horaires de ce jour de la semaine
        List<Horaire> horairesDuJour = horaireRepository
                .findByVeterinaireIdAndJourOrderByDebutAsc(veterinaireId, date.getDayOfWeek());

        // 3. On coupe chaque horaire en creneaux de 30 minutes
        for (Horaire h : horairesDuJour) {
            LocalDateTime debut = date.atTime(h.getDebut());
            LocalDateTime finHoraire = date.atTime(h.getFin());
            LocalDateTime fin = debut.plusMinutes(dureeCreneau);

            while (!fin.isAfter(finHoraire)) {
                if (!estAbsent(absences, debut, fin)) {
                    creneaux.add(new Creneau(debut, fin));
                }
                debut = fin;
                fin = debut.plusMinutes(dureeCreneau);
            }
        }

        // 4. Le message
        String message;
        if (creneaux.isEmpty()) {
            message = "Aucune disponibilite pour cette date";
        } else {
            message = creneaux.size() + " creneau(x) disponible(s)";
        }
        return new DisponibilitesResponse(veterinaireId, date, dureeCreneau, creneaux, message);
    }

    /** Vrai si une des absences touche la periode [debut, fin]. */
    private boolean estAbsent(List<Absence> absences, LocalDateTime debut, LocalDateTime fin) {
        for (Absence a : absences) {
            if (a.getDebut().isBefore(fin) && a.getFin().isAfter(debut)) {
                return true;
            }
        }
        return false;
    }
}
