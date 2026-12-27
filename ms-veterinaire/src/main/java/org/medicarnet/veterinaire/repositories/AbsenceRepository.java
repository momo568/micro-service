package org.medicarnet.veterinaire.repositories;

import org.medicarnet.veterinaire.entities.Absence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AbsenceRepository extends JpaRepository<Absence, Long> {

    /** Absences qui chevauchent la periode [debut, fin[ : absence.debut < fin ET absence.fin > debut */
    List<Absence> findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(Long veterinaireId, LocalDateTime fin, LocalDateTime debut);

    List<Absence> findByVeterinaireIdOrderByDebutAsc(Long veterinaireId);

    Optional<Absence> findByIdAndVeterinaireId(Long id, Long veterinaireId);
}
