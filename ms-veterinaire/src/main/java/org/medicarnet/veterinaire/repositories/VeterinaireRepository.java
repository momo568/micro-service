package org.medicarnet.veterinaire.repositories;

import org.medicarnet.veterinaire.entities.Veterinaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VeterinaireRepository extends JpaRepository<Veterinaire, Long> {

    List<Veterinaire> findByActifTrue();

    List<Veterinaire> findByActifTrueAndSpecialiteIgnoreCase(String specialite);

    Optional<Veterinaire> findByNumeroOrdre(String numeroOrdre);

    boolean existsByNumeroOrdre(String numeroOrdre);
}
