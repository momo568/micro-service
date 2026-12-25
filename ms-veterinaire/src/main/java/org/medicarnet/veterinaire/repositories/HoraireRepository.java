package org.medicarnet.veterinaire.repositories;  // le dossier où se trouve cette classe

import org.medicarnet.veterinaire.entities.Horaire;  // la table des horaires
import org.springframework.data.jpa.repository.JpaRepository;  // donne save, findById, findAll, delete...
import org.springframework.stereotype.Repository;  // classe qui parle à la base

import java.time.DayOfWeek;  // un jour de la semaine : MONDAY, TUESDAY...
import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

// ------------------------------------------------------------
// RÔLE  : chercher et enregistrer dans la base de données.
// IMAGE : la personne qui ouvre le tiroir et trouve la bonne fiche.
// ASTUCE: on écrit seulement le NOM de la méthode, Spring écrit le SQL.
// ------------------------------------------------------------
@Repository  // cette interface parle à la base de données
public interface HoraireRepository extends JpaRepository<Horaire, Long> {  // table Horaire, id de type Long

    // "Quels sont les horaires d'Amira ?"               -> toute sa semaine
    List<Horaire> findByVeterinaireId(Long veterinaireId);  // tous les horaires de ce docteur

    // "L'horaire 5 est-il à Amira ?"                    -> oui : le voici / non : rien
    Optional<Horaire> findByIdAndVeterinaireId(Long id, Long veterinaireId);  // cet horaire, seulement s'il est à ce docteur

    // "Quand Amira travaille-t-elle le lundi ?"         -> 09:00-12:00, puis 14:00-18:00
    // ses horaires d'un jour, triés du matin au soir
    List<Horaire> findByVeterinaireIdAndJourOrderByDebutAsc(Long veterinaireId, DayOfWeek jour);
}
