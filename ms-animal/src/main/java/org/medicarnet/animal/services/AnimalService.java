package org.medicarnet.animal.services;

import org.medicarnet.animal.dto.*;
import org.medicarnet.animal.entities.*;
import org.medicarnet.animal.events.VaccinEffectue;
import org.medicarnet.animal.exceptions.AccesRefuseException;
import org.medicarnet.animal.exceptions.ConflitException;
import org.medicarnet.animal.exceptions.DonneesInvalidesException;
import org.medicarnet.animal.exceptions.RessourceIntrouvableException;
import org.medicarnet.animal.repositories.AllergieRepository;
import org.medicarnet.animal.repositories.AnimalRepository;
import org.medicarnet.animal.repositories.ConsultationRepository;
import org.medicarnet.animal.repositories.VaccinationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AnimalService {

    private final AnimalRepository animaux;
    private final VaccinationRepository vaccinations;
    private final ConsultationRepository consultations;
    private final AllergieRepository allergies;
    private final CalendrierVaccinal calendrier;
    private final ApplicationEventPublisher evenements;

    public AnimalService(AnimalRepository animaux, VaccinationRepository vaccinations,
                         ConsultationRepository consultations, AllergieRepository allergies,
                         CalendrierVaccinal calendrier, ApplicationEventPublisher evenements) {
        this.animaux = animaux;
        this.vaccinations = vaccinations;
        this.consultations = consultations;
        this.allergies = allergies;
        this.calendrier = calendrier;
        this.evenements = evenements;
    }

    @Transactional
    public AnimalResponse creer(AnimalRequest req, Utilisateur u) {
        Long proprietaireId = req.getProprietaireId();
        if (u.estProprietaire()) {
            if (proprietaireId != null && !proprietaireId.equals(u.getId())) {
                throw new AccesRefuseException("Vous ne pouvez enregistrer que vos propres animaux");
            }
            proprietaireId = u.getId();
        }
        if (proprietaireId == null) {
            throw new DonneesInvalidesException("proprietaireId est obligatoire");
        }
        String identification = req.getIdentification() == null || req.getIdentification().isBlank()
                ? null : req.getIdentification().trim();
        if (identification != null && animaux.existsByIdentification(identification)) {
            throw new ConflitException("Un animal porte deja l'identification " + identification);
        }
        return AnimalResponse.de(animaux.save(new Animal(req.getNom().trim(), req.getEspece(), req.getRace(), req.getSexe(),
                req.getDateNaissance(), identification, req.getPoids(), proprietaireId)));
    }

    public AnimalResponse lire(Long id, Utilisateur u) {
        Animal animal = trouver(id);
        u.exigerAccesA(animal);
        return AnimalResponse.de(animal);
    }

    public List<AnimalResponse> listerParProprietaire(Long proprietaireId, Utilisateur u) {
        if (u.estProprietaire() && !proprietaireId.equals(u.getId())) {
            throw new AccesRefuseException("Vous ne pouvez lister que vos propres animaux");
        }
        return animaux.findByProprietaireIdOrderByNom(proprietaireId).stream().map(AnimalResponse::de).toList();
    }

    /** Carnet complet : proprietaire de l'animal, veterinaire, ou appel interne de ms-rendezvous. */
    public HistoriqueResponse historique(Long id, Utilisateur u) {
        u.exigerRole("PROPRIETAIRE", "VETERINAIRE");
        Animal animal = trouver(id);
        u.exigerAccesA(animal);
        return new HistoriqueResponse(
                AnimalResponse.de(animal),
                vaccinations.findByAnimal_IdOrderByDateDesc(id).stream().map(VaccinationResponse::de).toList(),
                consultations.findByAnimal_IdOrderByDateDesc(id).stream().map(ConsultationResponse::de).toList(),
                allergies.findByAnimal_IdOrderById(id).stream().map(AllergieResponse::de).toList());
    }

    /** Scenario principal : enregistre le vaccin, puis VaccinEventPublisher publie apres le commit. */
    @Transactional
    public VaccinationResponse vacciner(Long id, VaccinationRequest req, Utilisateur u) {
        u.exigerRole("VETERINAIRE");
        Long veterinaireId = u.numeroVeterinaire(req.getVeterinaireId());
        Animal animal = trouverActif(id);
        String vaccin = req.getVaccin().trim().toUpperCase(Locale.ROOT);
        LocalDate echeance = req.getProchaineEcheance() != null
                ? req.getProchaineEcheance()
                : calendrier.prochaineEcheance(animal.getEspece(), vaccin, req.getDate());
        if (echeance != null && !echeance.isAfter(req.getDate())) {
            throw new DonneesInvalidesException("prochaineEcheance doit etre posterieure a la date de vaccination");
        }
        Vaccination v = vaccinations.save(
                new Vaccination(animal, vaccin, req.getDate(), req.getLot(), echeance, veterinaireId));
        evenements.publishEvent(VaccinEffectue.de(v));
        return VaccinationResponse.de(v);
    }

    @Transactional
    public ConsultationResponse consulter(Long id, ConsultationRequest req, Utilisateur u) {
        u.exigerRole("VETERINAIRE");
        Long veterinaireId = u.numeroVeterinaire(req.getVeterinaireId());
        return ConsultationResponse.de(consultations.save(new Consultation(trouverActif(id), req.getDate(),
                req.getMotif(), req.getDiagnostic(), req.getTraitement(), veterinaireId)));
    }

    @Transactional
    public AllergieResponse ajouterAllergie(Long id, AllergieRequest req, Utilisateur u) {
        u.exigerRole("VETERINAIRE");
        return AllergieResponse.de(allergies.save(new Allergie(trouverActif(id), req.getLibelle().trim())));
    }

    @Transactional
    public AnimalResponse archiver(Long id, Utilisateur u) {
        u.exigerRole("VETERINAIRE", "SECRETAIRE", "ADMIN");
        Animal animal = trouver(id);
        animal.archiver();
        return AnimalResponse.de(animaux.save(animal));
    }

    private Animal trouver(Long id) {
        return animaux.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Animal " + id + " introuvable"));
    }

    private Animal trouverActif(Long id) {
        Animal animal = trouver(id);
        if (animal.getStatut() == StatutAnimal.ARCHIVE) {
            throw new ConflitException("Le carnet de l'animal " + id + " est archive");
        }
        return animal;
    }
}
