package org.medicarnet.veterinaire.repositories;  // le dossier où se trouve cette classe

import org.medicarnet.veterinaire.entities.Veterinaire;  // la table des docteurs
import org.springframework.data.jpa.repository.JpaRepository;  // donne save, findById, findAll, delete...
import org.springframework.stereotype.Repository;  // classe qui parle à la base

import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

// ------------------------------------------------------------
// RÔLE  : chercher et enregistrer dans la base de données.
// IMAGE : la personne qui ouvre le tiroir et trouve la bonne fiche.
// ASTUCE: on écrit seulement le NOM de la méthode, Spring écrit le SQL.
// ------------------------------------------------------------
@Repository  // cette interface parle à la base de données
public interface VeterinaireRepository extends JpaRepository<Veterinaire, Long> {  // table Veterinaire, id de type Long

    // "Quels docteurs travaillent ?"                    -> Amira, Karim, Sana
    List<Veterinaire> findByActifTrue();  // tous les docteurs actifs

    // "Quels docteurs travaillent pour les chiens ?"    -> Amira
    List<Veterinaire> findByActifTrueAndSpecialiteIgnoreCase(String specialite);  // actifs ET de cette spécialité (canine = CANINE)

    // "Qui a le numéro ORD-1001 ?"                      -> Amira
    Optional<Veterinaire> findByNumeroOrdre(String numeroOrdre);  // le docteur qui a ce numéro, ou rien

    // "Est-ce que ORD-1001 est déjà pris ?"             -> oui (true)
    boolean existsByNumeroOrdre(String numeroOrdre);  // ce numéro existe déjà ? oui / non
}
