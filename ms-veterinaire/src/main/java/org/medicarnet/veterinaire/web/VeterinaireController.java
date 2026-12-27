package org.medicarnet.veterinaire.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.medicarnet.veterinaire.dto.AbsenceRequest;
import org.medicarnet.veterinaire.dto.DisponibilitesResponse;
import org.medicarnet.veterinaire.dto.HoraireRequest;
import org.medicarnet.veterinaire.dto.VeterinaireRequest;
import org.medicarnet.veterinaire.entities.Absence;
import org.medicarnet.veterinaire.entities.Horaire;
import org.medicarnet.veterinaire.entities.Veterinaire;
import org.medicarnet.veterinaire.services.VeterinaireService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/veterinaires")
@RequiredArgsConstructor
public class VeterinaireController {

    private final VeterinaireService service;
    private final ControleAcces controleAcces;

    /** GET /api/veterinaires?specialite=CANINE */
    @GetMapping
    public List<Veterinaire> rechercher(@RequestParam(required = false) String specialite) {
        return service.rechercher(specialite);
    }

    /** GET /api/veterinaires/{id} -> 404 si inconnu */
    @GetMapping("/{id}")
    public Veterinaire getById(@PathVariable Long id) {
        return service.getById(id);
    }

    /** GET /api/veterinaires/{id}/disponibilites?date=2026-12-14 */
    @GetMapping("/{id}/disponibilites")
    public DisponibilitesResponse disponibilites(@PathVariable Long id,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.disponibilites(id, date);
    }

    /** POST /api/veterinaires (role ADMIN, controle a la Gateway) */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Veterinaire creer(@Valid @RequestBody VeterinaireRequest req) {
        return service.creer(req);
    }

    /** PUT /api/veterinaires/{id}/desactivation (ADMIN) : la fiche est conservee, mais n'apparait plus dans la recherche */
    @PutMapping("/{id}/desactivation")
    public Veterinaire desactiver(@PathVariable Long id) {
        return service.changerActif(id, false);
    }

    /** PUT /api/veterinaires/{id}/activation (ADMIN) */
    @PutMapping("/{id}/activation")
    public Veterinaire activer(@PathVariable Long id) {
        return service.changerActif(id, true);
    }

    @GetMapping("/{id}/horaires")
    public List<Horaire> horaires(@PathVariable Long id) {
        return service.horaires(id);
    }

    /** POST /api/veterinaires/{id}/horaires (VETERINAIRE pour lui-meme, SECRETAIRE ou ADMIN) */
    @PostMapping("/{id}/horaires")
    @ResponseStatus(HttpStatus.CREATED)
    public Horaire ajouterHoraire(
            @PathVariable Long id, @Valid @RequestBody HoraireRequest req,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        return service.ajouterHoraire(id, req);
    }

    @PutMapping("/{id}/horaires/{horaireId}")
    public Horaire modifierHoraire(
            @PathVariable Long id, @PathVariable Long horaireId, @Valid @RequestBody HoraireRequest req,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        return service.modifierHoraire(id, horaireId, req);
    }

    @DeleteMapping("/{id}/horaires/{horaireId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerHoraire(
            @PathVariable Long id, @PathVariable Long horaireId,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        service.supprimerHoraire(id, horaireId);
    }

    @GetMapping("/{id}/absences")
    public List<Absence> absences(@PathVariable Long id) {
        return service.absences(id);
    }

    /** POST /api/veterinaires/{id}/absences (VETERINAIRE pour lui-meme, SECRETAIRE ou ADMIN) */
    @PostMapping("/{id}/absences")
    @ResponseStatus(HttpStatus.CREATED)
    public Absence ajouterAbsence(
            @PathVariable Long id, @Valid @RequestBody AbsenceRequest req,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        return service.ajouterAbsence(id, req);
    }

    @PutMapping("/{id}/absences/{absenceId}")
    public Absence modifierAbsence(
            @PathVariable Long id, @PathVariable Long absenceId, @Valid @RequestBody AbsenceRequest req,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        return service.modifierAbsence(id, absenceId, req);
    }

    @DeleteMapping("/{id}/absences/{absenceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerAbsence(
            @PathVariable Long id, @PathVariable Long absenceId,
            @RequestHeader(value = ControleAcces.EN_TETE_ROLE, required = false) String role,
            @RequestHeader(value = ControleAcces.EN_TETE_VETERINAIRE, required = false) String monId) {
        controleAcces.verifierGestionPlanning(role, monId, id);
        service.supprimerAbsence(id, absenceId);
    }
}
