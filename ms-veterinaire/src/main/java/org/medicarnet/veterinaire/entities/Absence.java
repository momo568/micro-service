package org.medicarnet.veterinaire.entities;  // le dossier où se trouve cette classe

import com.fasterxml.jackson.annotation.JsonIgnore;  // pour ne pas montrer un champ dans le JSON
import jakarta.persistence.*;  // outils JPA : @Entity, @Id, @Column, @ManyToOne...
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.LocalDateTime;  // une date + une heure

// ------------------------------------------------------------
// RÔLE  : les congés d'un docteur, avec de vraies dates.
// HISTOIRE : Amira est absente le 30 décembre, motif : Formation.
// IMAGE : le mot d'absence qu'on donne à l'école.
// LIEN  : plusieurs absences pour un docteur (@ManyToOne).
// ------------------------------------------------------------
/** Conge ou absence d'un veterinaire (aucun creneau propose pendant cette periode). */
@Entity  // cette classe devient une table dans la base
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class Absence {  // quand le docteur est absent (avec une vraie date)
    @Id  // clé primaire : identifie chaque ligne
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // la base donne le numéro : 1, 2, 3...
    private Long id;  // numéro de l'absence
    private LocalDateTime debut;  // début : date + heure
    private LocalDateTime fin;  // fin : date + heure
    private String motif;  // la raison, ex : Congé (facultatif)
    @ManyToOne(optional = false)  // PLUSIEURS lignes pour UN docteur (obligatoire)
    @JsonIgnore  // ne pas répéter le docteur dans le JSON
    private Veterinaire veterinaire;  // quel docteur est absent (colonne veterinaire_id)
}
