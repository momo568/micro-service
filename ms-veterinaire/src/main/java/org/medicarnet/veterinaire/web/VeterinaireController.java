package org.medicarnet.veterinaire.web;  // le dossier où se trouve cette classe

import jakarta.validation.Valid;  // déclenche la vérification des données
import lombok.RequiredArgsConstructor;  // Lombok : crée le constructeur avec les champs "final"
import org.medicarnet.veterinaire.dto.AbsenceRequest;  // DTO : demande pour une absence
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;  // DTO : la réponse avec les créneaux
import org.medicarnet.veterinaire.dto.HoraireRequest;  // DTO : demande pour un horaire
import org.medicarnet.veterinaire.dto.VeterinaireRequest;  // DTO : demande pour créer un docteur
import org.medicarnet.veterinaire.entities.Absence;  // la table des absences
import org.medicarnet.veterinaire.entities.Horaire;  // la table des horaires
import org.medicarnet.veterinaire.entities.Veterinaire;  // la table des docteurs
import org.medicarnet.veterinaire.services.VeterinaireService;  // le service : les règles du métier
import org.springframework.format.annotation.DateTimeFormat;  // indique le format d'une date
import org.springframework.http.HttpStatus;  // les codes HTTP : 200, 201, 404...
import org.springframework.web.bind.annotation.*;  // @RestController, @GetMapping, @PostMapping...

import java.time.LocalDate;  // une date : 28/12/2026
import java.util.List;  // une liste

// ------------------------------------------------------------
// RÔLE  : la porte d'entrée. Il reçoit la demande et appelle le service.
// IMAGE : le serveur du restaurant. Il ne cuisine pas.
// ASTUCE: GET = lire, POST = créer, PUT = modifier, DELETE = supprimer.
// ------------------------------------------------------------
@RestController  // reçoit les demandes web et répond en JSON
@RequestMapping("/api/veterinaires")  // début de toutes les adresses de cette classe
@RequiredArgsConstructor  // constructeur avec les champs "final" : Spring les donne
public class VeterinaireController {  // la porte d'entrée : reçoit la demande, appelle le service

    private final VeterinaireService service;  // le service qui fait le travail
    private final ControleAcces controleAcces;  // le vigile qui vérifie les droits

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami cherche un docteur.
    //   Cas 1 : GET /api/veterinaires                    -> tous les docteurs actifs
    //   Cas 2 : GET /api/veterinaires?specialite=CANINE  -> Amira
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** GET /api/veterinaires?specialite=CANINE */
    @GetMapping  // GET = LIRE
    // @RequestParam = après le "?" ; pas obligatoire
    public List<Veterinaire> rechercher(@RequestParam(required = false) String specialite) {
        return service.rechercher(specialite);  // passe la demande au service
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami veut la fiche d'un seul docteur.
    //   Cas 1 : GET /api/veterinaires/1   -> Amira
    //   Cas 2 : GET /api/veterinaires/999 -> erreur 404
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** GET /api/veterinaires/{id} -> 404 si inconnu */
    @GetMapping("/{id}")  // GET = LIRE ; {id} = une valeur qui change
    public Veterinaire getById(@PathVariable Long id) {  // @PathVariable prend l'id dans l'adresse
        return service.getById(id);  // demande la fiche au service
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sami veut les heures libres d'Amira le 28 décembre.
    //   GET /api/veterinaires/1/disponibilites?date=2026-12-28 -> 14 créneaux
    //   LIEN : ms-rendezvous (Oggar) utilisera aussi cette adresse
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** GET /api/veterinaires/{id}/disponibilites?date=2026-12-14 */
    @GetMapping("/{id}/disponibilites")  // GET = LIRE les créneaux libres
    public DisponibilitesResponse disponibilites(@PathVariable Long id,  // quel docteur ?
                                                 // quel jour ? le texte 2026-12-28 devient une date
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.disponibilites(id, date);  // le service calcule les créneaux
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : l'admin ajoute Dr Leila.
    //   Cas 1 : formulaire correct        -> 201, elle est créée
    //   Cas 2 : nom vide ou faux email    -> 400
    //   Cas 3 : numéro d'ordre déjà pris  -> 409
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** POST /api/veterinaires (role ADMIN, controle a la Gateway) */
    @PostMapping  // POST = CRÉER
    @ResponseStatus(HttpStatus.CREATED)  // répond 201 = créé
    public Veterinaire creer(@Valid @RequestBody VeterinaireRequest req) {  // @RequestBody lit le JSON, @Valid le vérifie
        return service.creer(req);  // le service crée le docteur
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sana quitte la clinique.
    //   PUT /api/veterinaires/3/desactivation -> on ne la voit plus dans la liste
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** PUT /api/veterinaires/{id}/desactivation (ADMIN) : la fiche est conservee, mais n'apparait plus dans la recherche */
    @PutMapping("/{id}/desactivation")  // PUT = MODIFIER
    public Veterinaire desactiver(@PathVariable Long id) {  // désactiver un docteur
        return service.changerActif(id, false);  // actif = false
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Sana revient.
    //   PUT /api/veterinaires/3/activation -> on la voit de nouveau
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** PUT /api/veterinaires/{id}/activation (ADMIN) */
    @PutMapping("/{id}/activation")  // PUT = MODIFIER
    public Veterinaire activer(@PathVariable Long id) {  // réactiver un docteur
        return service.changerActif(id, true);  // actif = true
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Ines veut voir la semaine d'Amira.
    //   GET /api/veterinaires/1/horaires -> lundi 09:00-12:00, lundi 14:00-18:00...
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @GetMapping("/{id}/horaires")  // GET = LIRE les horaires
    public List<Horaire> horaires(@PathVariable Long id) {  // de quel docteur ?
        return service.horaires(id);  // demande la liste au service
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : on ajoute un horaire à Amira (docteur 1).
    //   Cas 1 : Amira elle-même, Ines ou l'admin -> 201, c'est ajouté
    //   Cas 2 : Karim essaie                     -> 403, pas le droit
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** POST /api/veterinaires/{id}/horaires (VETERINAIRE pour lui-meme, SECRETAIRE ou ADMIN) */
    @PostMapping("/{id}/horaires")  // POST = CRÉER
    @ResponseStatus(HttpStatus.CREATED)  // répond 201 = créé
    public Horaire ajouterHoraire(  // ajouter
            @PathVariable Long id, @Valid @RequestBody HoraireRequest req,  // quel docteur + les données (JSON vérifié)
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        return service.ajouterHoraire(id, req);  // 2. le service enregistre
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : on change l'horaire 5 d'Amira.
    //   PUT /api/veterinaires/1/horaires/5 : docteur 1, horaire 5
    //   D'abord le droit, ensuite le travail.
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @PutMapping("/{id}/horaires/{horaireId}")  // PUT = MODIFIER
    public Horaire modifierHoraire(  // modifier
            // quel docteur, quelle ligne, nouvelles données
            @PathVariable Long id, @PathVariable Long horaireId, @Valid @RequestBody HoraireRequest req,
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        return service.modifierHoraire(id, horaireId, req);  // 2. le service modifie
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : on supprime l'horaire 5 d'Amira.
    //   DELETE /api/veterinaires/1/horaires/5 -> 204, supprimé
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @DeleteMapping("/{id}/horaires/{horaireId}")  // DELETE = SUPPRIMER
    @ResponseStatus(HttpStatus.NO_CONTENT)  // répond 204 = supprimé, rien à afficher
    public void supprimerHoraire(  // void = ne renvoie rien
            @PathVariable Long id, @PathVariable Long horaireId,  // quel docteur, quelle ligne
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        service.supprimerHoraire(id, horaireId);  // 2. le service supprime
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Ines veut voir les absences d'Amira.
    //   GET /api/veterinaires/1/absences -> 30 décembre : Formation...
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @GetMapping("/{id}/absences")  // GET = LIRE les absences
    public List<Absence> absences(@PathVariable Long id) {  // de quel docteur ?
        return service.absences(id);  // demande la liste au service
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira part en congé.
    //   Cas 1 : Amira elle-même, Ines ou l'admin -> 201, c'est noté
    //   Cas 2 : Sami (propriétaire) essaie       -> 403, pas le droit
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** POST /api/veterinaires/{id}/absences (VETERINAIRE pour lui-meme, SECRETAIRE ou ADMIN) */
    @PostMapping("/{id}/absences")  // POST = CRÉER
    @ResponseStatus(HttpStatus.CREATED)  // répond 201 = créé
    public Absence ajouterAbsence(  // ajouter
            @PathVariable Long id, @Valid @RequestBody AbsenceRequest req,  // quel docteur + les données (JSON vérifié)
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        return service.ajouterAbsence(id, req);  // 2. le service enregistre
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : le congé d'Amira change de dates.
    //   PUT /api/veterinaires/1/absences/2 : docteur 1, absence 2
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @PutMapping("/{id}/absences/{absenceId}")  // PUT = MODIFIER
    public Absence modifierAbsence(  // modifier
            // quel docteur, quelle ligne, nouvelles données
            @PathVariable Long id, @PathVariable Long absenceId, @Valid @RequestBody AbsenceRequest req,
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        return service.modifierAbsence(id, absenceId, req);  // 2. le service modifie
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : le congé est annulé.
    //   DELETE /api/veterinaires/1/absences/2 -> 204, supprimé
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @DeleteMapping("/{id}/absences/{absenceId}")  // DELETE = SUPPRIMER
    @ResponseStatus(HttpStatus.NO_CONTENT)  // répond 204 = supprimé, rien à afficher
    public void supprimerAbsence(  // void = ne renvoie rien
            @PathVariable Long id, @PathVariable Long absenceId,  // quel docteur, quelle ligne
            // qui demande ? (ADMIN, SECRETAIRE, VETERINAIRE...)
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            // le numéro de fiche du docteur connecté
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);  // 1. a-t-il le droit ? (sinon 403)
        service.supprimerAbsence(id, absenceId);  // 2. le service supprime
    }
}
