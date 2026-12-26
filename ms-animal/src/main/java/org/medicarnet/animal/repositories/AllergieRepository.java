package org.medicarnet.animal.repositories;

import org.medicarnet.animal.entities.Allergie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllergieRepository extends JpaRepository<Allergie, Long> {

    List<Allergie> findByAnimal_IdOrderById(Long animalId);
}
