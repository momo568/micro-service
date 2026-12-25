package org.medicarnet.veterinaire.repositories;  // le dossier où se trouve cette classe

import org.medicarnet.veterinaire.entities.Absence;  // la table des absences
import org.springframework.data.jpa.repository.JpaRepository;  // donne save, findById, findAll, delete...
import org.springframework.stereotype.Repository;  // classe qui parle à la base

import java.time.LocalDateTime;  // une date + une heure
import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

// ------------------------------------------------------------
// RÔLE  : chercher et enregistrer dans la base de données.
// IMAGE : la personne qui ouvre le tiroir et trouve la bonne fiche.
// ASTUCE: on écrit seulement le NOM de la méthode, Spring écrit le SQL.
// ------------------------------------------------------------
@Repository  // cette interface parle à la base de données
public interface AbsenceRepository extends JpaRepository<Absence, Long> {  // table Absence, id de type Long

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // "Amira est-elle absente le 30 décembre ?"         -> oui : Formation
    //   Deux conditions : l'absence commence AVANT la fin du jour, et finit APRÈS le début du jour.
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** Absences qui chevauchent la periode [debut, fin[ : absence.debut < fin ET absence.fin > debut */
    // les absences de ce docteur qui touchent une période (ex : une journée)
    List<Absence> findByVeterinaireIdAndDebutLessThanAndFinGreaterThan(Long veterinaireId, LocalDateTime fin, LocalDateTime debut);

    // "Quelles sont les absences d'Amira ?"             -> toutes, triées par date
    // toutes ses absences, de la plus ancienne à la plus récente
    List<Absence> findByVeterinaireIdOrderByDebutAsc(Long veterinaireId);

    // "L'absence 2 est-elle à Amira ?"                  -> oui : la voici / non : rien
    Optional<Absence> findByIdAndVeterinaireId(Long id, Long veterinaireId);  // cette absence, seulement si elle est à ce docteur
}
