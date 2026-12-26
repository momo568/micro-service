package org.medicarnet.animal.events;

import org.medicarnet.animal.entities.Vaccination;
import org.medicarnet.animal.repositories.VaccinationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Renvoie les evenements que Kafka n'a pas recus (broker en panne).
 * Un doublon eventuel garde le meme idEvenement : ms-rendezvous l'ignore.
 */
@Component
public class RepriseEvenementsJob {

    private final VaccinationRepository vaccinations;
    private final VaccinEventPublisher publisher;

    public RepriseEvenementsJob(VaccinationRepository vaccinations, VaccinEventPublisher publisher) {
        this.vaccinations = vaccinations;
        this.publisher = publisher;
    }

    @Scheduled(initialDelayString = "${medicarnet.evenements.reprise-ms:60000}",
            fixedDelayString = "${medicarnet.evenements.reprise-ms:60000}")
    public void republier() {
        for (Vaccination v : vaccinations.trouverEvenementsNonPublies()) {
            boolean publie = publisher.publier(VaccinEffectue.de(v)).join();
            if (!publie) {
                return; // broker toujours en panne : on reessaiera au prochain passage
            }
        }
    }
}
