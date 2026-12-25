package org.medicarnet.veterinaire.dto;  // le dossier où se trouve cette classe

import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.LocalDateTime;  // une date + une heure

// ------------------------------------------------------------
// RÔLE  : un morceau de temps libre, ex : 09:00 -> 09:30.
// HISTOIRE : Amira travaille 09:00-10:00 -> 2 créneaux : 09:00-09:30 et 09:30-10:00.
// IMAGE : une séance de cinéma.
// LIEN  : DisponibilitesResponse contient une liste de Creneau.
// ------------------------------------------------------------
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class Creneau {  // SORTIE : un morceau de temps libre pour un rendez-vous

    private LocalDateTime debut;  // ex : 28 décembre à 09:00
    private LocalDateTime fin;  // ex : 28 décembre à 09:30
}
