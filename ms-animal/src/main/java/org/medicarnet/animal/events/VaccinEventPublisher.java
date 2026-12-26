package org.medicarnet.animal.events;

import org.medicarnet.animal.repositories.VaccinationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.CompletableFuture;

/** Producteur Kafka de ms-animal. */
@Service
public class VaccinEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(VaccinEventPublisher.class);

    private final KafkaTemplate<String, VaccinEffectue> kafkaTemplate;
    private final VaccinationRepository vaccinations;
    private final String topic;

    public VaccinEventPublisher(KafkaTemplate<String, VaccinEffectue> kafkaTemplate,
                                VaccinationRepository vaccinations,
                                @Value("${medicarnet.kafka.topic.vaccin-effectue}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.vaccinations = vaccinations;
        this.topic = topic;
    }

    /** AFTER_COMMIT : aucun message n'est envoye pour une vaccination finalement annulee en base. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void apresEnregistrement(VaccinEffectue evt) {
        publier(evt);
    }

    /**
     * Cle = animalId : les vaccins d'un animal restent dans la meme partition, donc dans l'ordre.
     * Renvoie false (sans exception) si Kafka est en panne ; RepriseEvenementsJob renverra le message.
     */
    public CompletableFuture<Boolean> publier(VaccinEffectue evt) {
        try {
            return kafkaTemplate.send(topic, String.valueOf(evt.getAnimalId()), evt)
                    .handle((ok, ex) -> {
                        if (ex != null) {
                            return echec(evt, ex);
                        }
                        vaccinations.marquerPublie(evt.getIdEvenement());
                        log.info("VaccinEffectue {} publie (animal {})", evt.getIdEvenement(), evt.getAnimalId());
                        return true;
                    });
        } catch (RuntimeException ex) {
            return CompletableFuture.completedFuture(echec(evt, ex));
        }
    }

    private boolean echec(VaccinEffectue evt, Throwable ex) {
        log.error("Echec publication {} : nouvelle tentative programmee ({})", evt.getIdEvenement(), ex.getMessage());
        return false;
    }
}
