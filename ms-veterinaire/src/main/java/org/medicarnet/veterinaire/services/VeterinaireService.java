package org.medicarnet.veterinaire.services;  // le dossier où se trouve cette classe

import lombok.RequiredArgsConstructor;  // Lombok : crée le constructeur avec les champs "final"
import org.medicarnet.veterinaire.dto.AbsenceRequest;  // DTO : demande pour une absence
import org.medicarnet.veterinaire.dto.Creneau;  // DTO : un morceau de temps libre
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;  // DTO : la réponse avec les créneaux
import org.medicarnet.veterinaire.dto.HoraireRequest;  // DTO : demande pour un horaire
import org.medicarnet.veterinaire.dto.VeterinaireRequest;  // DTO : demande pour créer un docteur
import org.medicarnet.veterinaire.entities.Absence;  // la table des absences
import org.medicarnet.veterinaire.entities.Horaire;  // la table des horaires
import org.medicarnet.veterinaire.entities.Veterinaire;  // la table des docteurs
import org.medicarnet.veterinaire.exceptions.ConflitException;  // erreur 409
import org.medicarnet.veterinaire.exceptions.DonneeInvalideException;  // erreur 400
import org.medicarnet.veterinaire.exceptions.RessourceIntrouvableException;  // erreur 404
import org.medicarnet.veterinaire.repositories.AbsenceRepository;  // cherche dans la table des absences
import org.medicarnet.veterinaire.repositories.HoraireRepository;  // cherche dans la table des horaires
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;  // cherche dans la table des docteurs
import org.springframework.beans.factory.annotation.Value;  // lit un réglage (Config Server)
import org.springframework.stereotype.Service;  // classe avec les règles du métier
import org.springframework.transaction.annotation.Transactional;  // tout ou rien

import java.time.LocalDate;  // une date : 28/12/2026
import java.time.LocalDateTime;  // une date + une heure
import java.util.ArrayList;  // une liste modifiable
import java.util.Comparator;  // sert à trier
import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

// ------------------------------------------------------------
// RÔLE  : le cerveau. Toutes les règles du métier sont ici.
// IMAGE : le cuisinier. Le Controller lui donne la commande, il prépare le plat.
// ASTUCE: pour créer -> V-N-S-S : Vérifier, New, Set, Save.
// ------------------------------------------------------------
@Service  // cette classe contient les règles du métier
@RequiredArgsConstructor  // constructeur avec les champs "final" : Spring les donne
public class VeterinaireService {  // le cerveau : toutes les règles sont ici

    private final VeterinaireRepository veterinaireRepository;  // pour chercher les docteurs
    private final HoraireRepository horaireRepository;  // pour chercher les horaires
    private final AbsenceRepository absenceRepository;  // pour chercher les absences

    /** Duree d'un creneau en minutes, lue dans le Config Server (30 par defaut) */
    @Value("${medicarnet.creneau.duree-minutes:30}")  // lit ce réglage ; s'il n'existe pas, prend 30
    private int dureeCreneau;  // durée d'un rendez-vous en minutes

    // ==================== VETERINAIRES ====================

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami cherche un docteur.
    //   Cas 1 : "Je veux voir les docteurs."           -> on donne TOUS les docteurs actifs
    //   Cas 2 : "Je veux un docteur pour chien."       -> on donne seulement Amira (CANINE)
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    public List<Veterinaire> rechercher(String specialite) {  // chercher des docteurs
        if (specialite == null || specialite.isBlank()) {  // SI Sami n'a rien précisé (null = rien, || = ou, isBlank = vide)...
            return veterinaireRepository.findByActifTrue();  // ...ALORS donne tous les docteurs actifs
        }
        // SINON donne seulement cette spécialité (trim = enlève les espaces autour)
        return veterinaireRepository.findByActifTrueAndSpecialiteIgnoreCase(specialite.trim());
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami demande UN docteur par son numéro.
    //   Cas 1 : le numéro 1   -> voici la fiche d'Amira
    //   Cas 2 : le numéro 999 -> il n'existe pas, erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    public Veterinaire getById(Long id) {  // trouver UN docteur par son numéro
        Optional<Veterinaire> resultat = veterinaireRepository.findById(id);  // cherche ; Optional = une boîte : un docteur, ou rien
        if (resultat.isEmpty()) {  // SI la boîte est vide...
            throw new RessourceIntrouvableException("Veterinaire " + id + " introuvable");  // ...ALORS erreur 404
        }
        return resultat.get();  // SINON ouvre la boîte et donne ce qu'il y a dedans
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : la clinique embauche Dr Leila. L'admin remplit un formulaire (req).
    //   Cas 1 : son numéro d'ordre est déjà pris  -> erreur 409
    //   Cas 2 : son numéro d'ordre est libre      -> on crée sa fiche
    //   ASTUCE : V-N-S-S = Vérifier, New, Set, Save
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Veterinaire creer(VeterinaireRequest req) {  // créer un docteur
        if (veterinaireRepository.existsByNumeroOrdre(req.getNumeroOrdre())) {  // 1. VÉRIFIER : SI ce numéro est déjà pris...
            // ...ALORS erreur 409
            throw new ConflitException("Un veterinaire avec le numero d'ordre " + req.getNumeroOrdre() + " existe deja");
        }

        Veterinaire v = new Veterinaire();  // 2. NEW : prends une fiche vide
        v.setNom(req.getNom());  // 3. SET : lis le nom sur le formulaire (get), écris-le sur la fiche (set)
        v.setPrenom(req.getPrenom());  // pareil pour le prénom
        v.setSpecialite(req.getSpecialite().trim().toUpperCase());  // " canine " devient "CANINE"
        v.setNumeroOrdre(req.getNumeroOrdre());  // pareil pour le numéro d'ordre
        v.setEmail(req.getEmail());  // pareil pour l'email
        v.setActif(true);  // elle travaille dès maintenant
        v = veterinaireRepository.save(v);  // 4. SAVE : range la fiche, la base lui donne un numéro (id)

        if (req.getHoraires() != null) {  // SI l'admin a donné des horaires (!= null = il y a quelque chose)...
            for (HoraireRequest h : req.getHoraires()) {  // ...POUR CHAQUE horaire de la liste
                ajouterHoraire(v.getId(), h);  // ajoute-le à ce docteur
            }
        }
        return v;  // donne la fiche terminée
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sana quitte la clinique, puis elle revient.
    //   Cas 1 : actif = false -> on ne la voit plus dans la liste (mais sa fiche reste)
    //   Cas 2 : actif = true  -> on la voit de nouveau
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** On desactive sans supprimer, car des rendez-vous peuvent utiliser cette fiche. */
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Veterinaire changerActif(Long id, boolean actif) {  // activer ou désactiver un docteur
        Veterinaire v = getById(id);  // trouve le docteur (sinon 404)
        v.setActif(actif);  // écris true ou false sur sa fiche
        return veterinaireRepository.save(v);  // enregistre le changement
    }

    // ==================== HORAIRES ====================

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Ines, la secrétaire, veut voir la semaine d'Amira.
    //   Cas 1 : le docteur existe     -> ses horaires, du lundi au dimanche
    //   Cas 2 : le docteur 999        -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    public List<Horaire> horaires(Long veterinaireId) {  // voir toute la semaine d'un docteur
        getById(veterinaireId);  // vérifie que le docteur existe (sinon 404)
        // ses horaires, dans une liste modifiable
        List<Horaire> liste = new ArrayList<>(horaireRepository.findByVeterinaireId(veterinaireId));
        // Tri en Java : en base le jour est un texte, FRIDAY serait avant MONDAY
        liste.sort(Comparator.comparing(Horaire::getJour).thenComparing(Horaire::getDebut));  // trie par jour, puis par heure
        return liste;  // renvoie la liste triée
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira veut aussi travailler le samedi de 09:00 à 12:00.
    //   Cas 1 : tout est correct                       -> on ajoute l'horaire
    //   Cas 2 : il se mélange avec un autre horaire    -> erreur 409
    //   Cas 3 : la fin est avant le début              -> erreur 400
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Horaire ajouterHoraire(Long veterinaireId, HoraireRequest req) {  // ajouter un horaire
        Veterinaire v = getById(veterinaireId);  // trouve le docteur (sinon 404)
        verifierHoraire(veterinaireId, req, null);  // l'horaire est-il correct ? (null = aucun à ignorer)

        Horaire h = new Horaire();  // prends une feuille d'horaire vide
        h.setJour(req.getJour());  // le jour
        h.setDebut(req.getDebut());  // l'heure de début
        h.setFin(req.getFin());  // l'heure de fin
        h.setVeterinaire(v);  // écris à quel docteur il est
        return horaireRepository.save(h);  // enregistre et renvoie l'horaire
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : le lundi, Amira veut commencer à 10:00 au lieu de 09:00.
    //   Cas 1 : l'horaire est à Amira     -> on change les heures
    //   Cas 2 : l'horaire est à Karim     -> erreur 404 (elle ne peut pas y toucher)
    //   DIFFÉRENCE : ajouter = feuille neuve (new) ; modifier = ancienne feuille (trouver)
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Horaire modifierHoraire(Long veterinaireId, Long horaireId, HoraireRequest req) {  // modifier un horaire
        Horaire h = trouverHoraire(veterinaireId, horaireId);  // trouve l'horaire de ce docteur (sinon 404)
        verifierHoraire(veterinaireId, req, horaireId);  // correct ? (on ignore l'horaire qu'on modifie)
        h.setJour(req.getJour());  // le jour
        h.setDebut(req.getDebut());  // l'heure de début
        h.setFin(req.getFin());  // l'heure de fin
        return horaireRepository.save(h);  // enregistre et renvoie l'horaire
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira ne travaille plus le samedi.
    //   Cas 1 : l'horaire est à Amira -> on le supprime
    //   Cas 2 : l'horaire n'est pas à elle -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public void supprimerHoraire(Long veterinaireId, Long horaireId) {  // supprimer un horaire
        Horaire h = trouverHoraire(veterinaireId, horaireId);  // trouve l'horaire de ce docteur (sinon 404)
        horaireRepository.delete(h);  // le supprime de la base
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : on demande l'horaire 5 d'Amira.
    //   Cas 1 : l'horaire 5 est bien à Amira   -> on le donne
    //   Cas 2 : l'horaire 5 est à Karim        -> erreur 404
    //   IMAGE : à la poste, il faut le numéro du colis ET ton nom
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** 404 aussi si l'horaire appartient a un autre veterinaire. */
    private Horaire trouverHoraire(Long veterinaireId, Long horaireId) {  // private = utilisée seulement dans cette classe
        // bon horaire ET bon docteur
        Optional<Horaire> resultat = horaireRepository.findByIdAndVeterinaireId(horaireId, veterinaireId);
        if (resultat.isEmpty()) {  // SI la boîte est vide...
            throw new RessourceIntrouvableException(  // erreur 404 avec ce message :
                    "Horaire " + horaireId + " introuvable pour le veterinaire " + veterinaireId);  // le texte affiché
        }
        return resultat.get();  // SINON ouvre la boîte et donne ce qu'il y a dedans
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira travaille déjà le lundi de 09:00 à 12:00.
    //   Cas 1 : elle ajoute 13:00 -> 11:00 -> la fin est avant le début, erreur 400
    //   Cas 2 : elle ajoute 11:00 -> 13:00 -> 11:00-12:00 est compté deux fois, erreur 409
    //   Cas 3 : elle ajoute 12:00 -> 13:00 -> juste après, c'est accepté
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** La fin doit etre apres le debut, et deux horaires du meme jour ne doivent pas se chevaucher. */
    // vérifier un horaire avant de l'enregistrer
    private void verifierHoraire(Long veterinaireId, HoraireRequest req, Long horaireIgnore) {
        if (!req.getFin().isAfter(req.getDebut())) {  // SI la fin n'est PAS après le début (! = pas)...
            throw new DonneeInvalideException("L'heure de fin doit etre apres l'heure de debut");  // ...ALORS erreur 400
        }
        List<Horaire> horairesDuJour =  // ses horaires du même jour :
                // on les cherche dans la base
                horaireRepository.findByVeterinaireIdAndJourOrderByDebutAsc(veterinaireId, req.getJour());
        for (Horaire h : horairesDuJour) {  // POUR CHAQUE horaire de ce jour
            if (h.getId().equals(horaireIgnore)) {  // SI c'est celui qu'on modifie, on ne le compare pas
                continue; // c'est l'horaire qu'on est en train de modifier
            }
            if (h.getDebut().isBefore(req.getFin()) && h.getFin().isAfter(req.getDebut())) {  // SI les deux se mélangent (&& = et)...
                throw new ConflitException("Cet horaire chevauche un autre horaire du meme jour");  // ...ALORS erreur 409
            }
        }
    }

    // ==================== ABSENCES ====================

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Ines veut voir les absences d'Amira.
    //   Cas 1 : le docteur existe -> ses absences, triées par date
    //   Cas 2 : le docteur 999    -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    public List<Absence> absences(Long veterinaireId) {  // voir les absences d'un docteur
        getById(veterinaireId);  // vérifie que le docteur existe (sinon 404)
        return absenceRepository.findByVeterinaireIdOrderByDebutAsc(veterinaireId);  // triées par date
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira part en formation le 30 décembre.
    //   Cas 1 : les dates sont correctes      -> on note son absence
    //   Cas 2 : la fin est avant le début     -> erreur 400
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Absence ajouterAbsence(Long veterinaireId, AbsenceRequest req) {  // ajouter une absence
        Veterinaire v = getById(veterinaireId);  // trouve le docteur (sinon 404)
        verifierAbsence(req);  // les dates sont-elles correctes ?

        Absence a = new Absence();  // prends une feuille d'absence vide
        a.setDebut(req.getDebut());  // le début
        a.setFin(req.getFin());  // la fin
        a.setMotif(req.getMotif());  // la raison
        a.setVeterinaire(v);  // écris quel docteur est absent
        return absenceRepository.save(a);  // enregistre et renvoie l'absence
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : la formation d'Amira dure un jour de plus.
    //   Cas 1 : l'absence est à Amira  -> on change les dates
    //   Cas 2 : elle n'est pas à elle  -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public Absence modifierAbsence(Long veterinaireId, Long absenceId, AbsenceRequest req) {  // modifier une absence
        Absence a = trouverAbsence(veterinaireId, absenceId);  // trouve l'absence de ce docteur (sinon 404)
        verifierAbsence(req);  // les dates sont-elles correctes ?
        a.setDebut(req.getDebut());  // le début
        a.setFin(req.getFin());  // la fin
        a.setMotif(req.getMotif());  // la raison
        return absenceRepository.save(a);  // enregistre et renvoie l'absence
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : la formation est annulée, Amira sera là.
    //   On supprime l'absence : ses créneaux reviennent.
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Transactional  // tout ou rien : si une erreur arrive, on annule tout
    public void supprimerAbsence(Long veterinaireId, Long absenceId) {  // supprimer une absence
        Absence a = trouverAbsence(veterinaireId, absenceId);  // trouve l'absence de ce docteur (sinon 404)
        absenceRepository.delete(a);  // la supprime de la base
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : comme trouverHoraire, mais pour une absence.
    //   Cas 1 : l'absence est à ce docteur   -> on la donne
    //   Cas 2 : elle est à un autre docteur  -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** 404 aussi si l'absence appartient a un autre veterinaire. */
    private Absence trouverAbsence(Long veterinaireId, Long absenceId) {  // chercher une absence de ce docteur
        // bonne absence ET bon docteur
        Optional<Absence> resultat = absenceRepository.findByIdAndVeterinaireId(absenceId, veterinaireId);
        if (resultat.isEmpty()) {  // SI la boîte est vide...
            throw new RessourceIntrouvableException(  // erreur 404 avec ce message :
                    "Absence " + absenceId + " introuvable pour le veterinaire " + veterinaireId);  // le texte affiché
        }
        return resultat.get();  // SINON ouvre la boîte et donne ce qu'il y a dedans
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Ines se trompe de dates.
    //   Cas 1 : du 5 au 9 janvier -> correct
    //   Cas 2 : du 9 au 5 janvier -> à l'envers, erreur 400
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    private void verifierAbsence(AbsenceRequest req) {  // vérifier les dates d'une absence
        if (!req.getFin().isAfter(req.getDebut())) {  // SI la fin n'est PAS après le début (! = pas)...
            throw new DonneeInvalideException("La fin de l'absence doit etre apres son debut");  // ...ALORS erreur 400
        }
    }

    // ==================== CRENEAUX LIBRES ====================

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami demande "Quand est-ce que Dr Amira est libre ?"
    //   Cas 1 : le 28 décembre (lundi)          -> 14 créneaux de 30 minutes
    //   Cas 2 : le 30 décembre (en formation)   -> 0 créneau
    //   Cas 3 : un dimanche (elle ne travaille pas) -> 0 créneau
    //   Cas 4 : le docteur est désactivé        -> 0 créneau
    //   LE CALCUL : horaires - absences = créneaux libres
    //   ASTUCE : 1 heure = 2 créneaux. Matin 3 h -> 6, après-midi 4 h -> 8, total 14
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /**
     * Creneaux libres d'un jour = horaires de ce jour MOINS les absences.
     * Les rendez-vous deja pris ne sont pas connus ici : ms-rendezvous les controle a la reservation.
     */
    // LA PLUS IMPORTANTE : les créneaux libres d'un jour
    public DisponibilitesResponse disponibilites(Long veterinaireId, LocalDate date) {
        Veterinaire v = getById(veterinaireId);  // trouve le docteur (sinon 404)
        List<Creneau> creneaux = new ArrayList<>();  // prends un panier vide pour les créneaux libres

        if (!v.isActif()) {  // SI le docteur est désactivé...
            return new DisponibilitesResponse(veterinaireId, date, dureeCreneau, creneaux,  // ...ALORS réponds avec le panier vide
                    "Aucune disponibilite : veterinaire inactif");  // et ce message
        }

        // 1. Les absences qui touchent ce jour
        LocalDateTime debutJour = date.atStartOfDay();  // ex : 28 décembre à 00:00
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();  // le lendemain à 00:00
        List<Absence> absences = absenceRepository  // ses absences de ce jour :
                // commence avant la fin du jour ET finit après son début
                .findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(veterinaireId, finJour, debutJour);

        // 2. Les horaires de ce jour de la semaine
        List<Horaire> horairesDuJour = horaireRepository  // ses horaires de ce jour :
                // getDayOfWeek : 28 décembre -> MONDAY
                .findByVeterinaireIdAndJourOrderByDebutAsc(veterinaireId, date.getDayOfWeek());

        // 3. On coupe chaque horaire en creneaux de 30 minutes
        for (Horaire h : horairesDuJour) {  // POUR CHAQUE horaire de ce jour
            LocalDateTime debut = date.atTime(h.getDebut());  // début du 1er créneau : 09:00
            LocalDateTime finHoraire = date.atTime(h.getFin());  // fin du travail : 12:00
            LocalDateTime fin = debut.plusMinutes(dureeCreneau);  // fin du 1er créneau : 09:30

            while (!fin.isAfter(finHoraire)) {  // TANT QUE le créneau ne dépasse pas la fin du travail
                if (!estAbsent(absences, debut, fin)) {  // SI elle n'est pas absente...
                    creneaux.add(new Creneau(debut, fin));  // ...ALORS mets ce créneau dans le panier
                }
                debut = fin;  // avance : le prochain commence à 09:30
                fin = debut.plusMinutes(dureeCreneau);  // et finit à 10:00
            }
        }

        // 4. Le message
        String message;  // la phrase de résumé
        if (creneaux.isEmpty()) {  // SI le panier est vide...
            message = "Aucune disponibilite pour cette date";  // ...ALORS ce message
        } else {  // sinon
            message = creneaux.size() + " creneau(x) disponible(s)";  // SINON le nombre de créneaux (size = combien)
        }
        return new DisponibilitesResponse(veterinaireId, date, dureeCreneau, creneaux, message);  // la réponse complète
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira est absente de 09:15 à 10:00.
    //   Cas 1 : créneau 09:00-09:30 -> touché par l'absence -> true  (absente)
    //   Cas 2 : créneau 10:00-10:30 -> pas touché           -> false (elle est là)
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** Vrai si une des absences touche la periode [debut, fin]. */
    // le docteur est-il absent pendant ce créneau ?
    private boolean estAbsent(List<Absence> absences, LocalDateTime debut, LocalDateTime fin) {
        for (Absence a : absences) {  // POUR CHAQUE absence
            if (a.getDebut().isBefore(fin) && a.getFin().isAfter(debut)) {  // SI l'absence touche ce créneau...
                return true;  // ...ALORS oui, elle est absente
            }
        }
        return false;  // aucune absence ne touche : elle est là
    }
}
