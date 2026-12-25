package org.medicarnet.veterinaire.entities;  // le dossier où se trouve cette classe

import jakarta.persistence.*;  // outils JPA : @Entity, @Id, @Column, @ManyToOne...
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

// ------------------------------------------------------------
// RÔLE  : la fiche d'un docteur. Une classe @Entity = une table dans la base.
// HISTOIRE : Dr Amira Ben Salah, CANINE, ORD-1001, active. Une fiche = une ligne de la table.
// IMAGE : la fiche d'un élève à l'école (nom, prénom, numéro).
// LIEN  : Horaire et Absence sont reliés à cette classe.
// ------------------------------------------------------------
@Entity  // cette classe devient une table dans la base
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class Veterinaire {  // la fiche d'un docteur
    @Id  // clé primaire : identifie chaque ligne
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // la base donne le numéro : 1, 2, 3...
    private Long id;  // numéro dans la base (1, 2, 3...)
    private String nom;  // ex : Ben Salah
    private String prenom;  // ex : Amira
    /** Ex : CANINE, FELINE, NAC */
    private String specialite;  // type d'animaux soignés
    /** Numero d'inscription a l'Ordre des veterinaires (unique) */
    @Column(unique = true)  // deux docteurs ne peuvent pas avoir le même numéro
    private String numeroOrdre;  // numéro officiel du docteur, ex : ORD-1001
    private String email;  // son adresse email
    private boolean actif;  // true = il travaille, false = désactivé
}
