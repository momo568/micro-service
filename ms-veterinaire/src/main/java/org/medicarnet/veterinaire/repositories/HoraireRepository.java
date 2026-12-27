package org.medicarnet.veterinaire.repositories;

import org.medicarnet.veterinaire.entities.Horaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

@Repository
public interface HoraireRepository extends JpaRepository<Horaire, Long> {

    List<Horaire> findByVeterinaireId(Long veterinaireId);

    Optional<Horaire> findByIdAndVeterinaireId(Long id, Long veterinaireId);

    List<Horaire> findByVeterinaireIdAndJourOrderByDebutAsc(Long veterinaireId, DayOfWeek jour);
}
