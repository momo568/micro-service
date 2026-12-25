package org.medicarnet.veterinaire.entities;  // le dossier où se trouve cette classe

import com.fasterxml.jackson.annotation.JsonIgnore;  // pour ne pas montrer un champ dans le JSON
import jakarta.persistence.*;  // outils JPA : @Entity, @Id, @Column, @ManyToOne...
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.DayOfWeek;  // un jour de la semaine : MONDAY, TUESDAY...
import java.time.LocalTime;  // une heure seule : 09:00

// ------------------------------------------------------------
// RÔLE  : les heures de travail d'un docteur, chaque semaine.
// HISTOIRE : Amira travaille le lundi 09:00-12:00, le lundi 14:00-18:00, le mardi...
// IMAGE : l'emploi du temps de l'école.
// LIEN  : plusieurs horaires pour un docteur (@ManyToOne).
// ------------------------------------------------------------
/** Plage de travail d'un veterinaire pour un jour de la semaine (ex : lundi 09:00-12:00). */
@Entity  // cette classe devient une table dans la base
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class Horaire {  // quand le docteur travaille (se répète chaque semaine)
    @Id  // clé primaire : identifie chaque ligne
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // la base donne le numéro : 1, 2, 3...
    private Long id;  // numéro de l'horaire
    @Enumerated(EnumType.STRING)  // enregistre le mot "MONDAY", pas un chiffre
    private DayOfWeek jour;  // le jour, ex : MONDAY
    private LocalTime debut;  // heure de début, ex : 09:00
    private LocalTime fin;  // heure de fin, ex : 12:00
    @ManyToOne(optional = false)  // PLUSIEURS lignes pour UN docteur (obligatoire)
    @JsonIgnore  // ne pas répéter le docteur dans le JSON
    private Veterinaire veterinaire;  // à quel docteur est cet horaire (colonne veterinaire_id)
}
