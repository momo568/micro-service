package org.medicarnet.animal.repositories;

import org.medicarnet.animal.entities.Animal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

    boolean existsByIdentification(String identification);

    List<Animal> findByProprietaireIdOrderByNom(Long proprietaireId);
}
