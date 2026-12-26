package org.medicarnet.animal.repositories;

import org.medicarnet.animal.entities.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    List<Consultation> findByAnimal_IdOrderByDateDesc(Long animalId);
}
