package org.medicarnet.animal.repositories;

import org.medicarnet.animal.entities.Vaccination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface VaccinationRepository extends JpaRepository<Vaccination, Long> {

    List<Vaccination> findByAnimal_IdOrderByDateDesc(Long animalId);

    /** Evenements pas encore recus par Kafka ; l'animal est charge pour construire le message. */
    @Query("select v from Vaccination v join fetch v.animal where v.evenementPublie = false order by v.id")
    List<Vaccination> trouverEvenementsNonPublies();

    /** Appelee depuis le callback Kafka, hors de la transaction d'origine : nouvelle transaction. */
    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Query("update Vaccination v set v.evenementPublie = true where v.idEvenement = :idEvenement")
    int marquerPublie(@Param("idEvenement") String idEvenement);
}
