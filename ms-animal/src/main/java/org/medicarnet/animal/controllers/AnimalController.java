package org.medicarnet.animal.controllers;

import jakarta.validation.Valid;
import org.medicarnet.animal.dto.*;
import org.medicarnet.animal.services.AnimalService;
import org.medicarnet.animal.services.Utilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/animaux")
public class AnimalController {

    private static final String USER_ID = "X-User-Id";
    private static final String USER_ROLE = "X-User-Role";
    /** Numero de la fiche du docteur, ajoute par la Gateway a partir du JWT verifie */
    private static final String VETERINAIRE_ID = "X-Veterinaire-Id";

    private final AnimalService service;

    public AnimalController(AnimalService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnimalResponse creer(@Valid @RequestBody AnimalRequest req,
                                @RequestHeader(value = USER_ID, required = false) Long userId,
                                @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.creer(req, new Utilisateur(userId, role, null));
    }

    @GetMapping
    public List<AnimalResponse> lister(@RequestParam("proprietaireId") Long proprietaireId,
                                       @RequestHeader(value = USER_ID, required = false) Long userId,
                                       @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.listerParProprietaire(proprietaireId, new Utilisateur(userId, role, null));
    }

    @GetMapping("/{id}")
    public AnimalResponse lire(@PathVariable("id") Long id,
                               @RequestHeader(value = USER_ID, required = false) Long userId,
                               @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.lire(id, new Utilisateur(userId, role, null));
    }

    /** Appele par ms-rendezvous en Feign, sans en-tetes utilisateur. */
    @GetMapping("/{id}/historique")
    public HistoriqueResponse historique(@PathVariable("id") Long id,
                                         @RequestHeader(value = USER_ID, required = false) Long userId,
                                         @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.historique(id, new Utilisateur(userId, role, null));
    }

    @PostMapping("/{id}/vaccinations")
    @ResponseStatus(HttpStatus.CREATED)
    public VaccinationResponse vacciner(@PathVariable("id") Long id, @Valid @RequestBody VaccinationRequest req,
                                        @RequestHeader(value = USER_ID, required = false) Long userId,
                                        @RequestHeader(value = USER_ROLE, required = false) String role,
                                        @RequestHeader(value = VETERINAIRE_ID, required = false) Long veterinaireId) {
        return service.vacciner(id, req, new Utilisateur(userId, role, veterinaireId));
    }

    @PostMapping("/{id}/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsultationResponse consulter(@PathVariable("id") Long id, @Valid @RequestBody ConsultationRequest req,
                                          @RequestHeader(value = USER_ID, required = false) Long userId,
                                          @RequestHeader(value = USER_ROLE, required = false) String role,
                                          @RequestHeader(value = VETERINAIRE_ID, required = false) Long veterinaireId) {
        return service.consulter(id, req, new Utilisateur(userId, role, veterinaireId));
    }

    @PostMapping("/{id}/allergies")
    @ResponseStatus(HttpStatus.CREATED)
    public AllergieResponse ajouterAllergie(@PathVariable("id") Long id, @Valid @RequestBody AllergieRequest req,
                                            @RequestHeader(value = USER_ID, required = false) Long userId,
                                            @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.ajouterAllergie(id, req, new Utilisateur(userId, role, null));
    }

    @PutMapping("/{id}/archivage")
    public AnimalResponse archiver(@PathVariable("id") Long id,
                                   @RequestHeader(value = USER_ID, required = false) Long userId,
                                   @RequestHeader(value = USER_ROLE, required = false) String role) {
        return service.archiver(id, new Utilisateur(userId, role, null));
    }
}
