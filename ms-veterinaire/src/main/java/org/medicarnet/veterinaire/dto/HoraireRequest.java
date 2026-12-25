package org.medicarnet.veterinaire.dto;  // le dossier où se trouve cette classe

import jakarta.validation.constraints.NotNull;  // valeur obligatoire
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.DayOfWeek;  // un jour de la semaine : MONDAY, TUESDAY...
import java.time.LocalTime;  // une heure seule : 09:00

// ------------------------------------------------------------
// RÔLE  : ce que le client envoie pour ajouter ou modifier un horaire.
// HISTOIRE : Amira envoie : MONDAY, 09:00, 12:00.
// IMAGE : un formulaire avec 3 cases obligatoires.
// LIEN  : le Controller le reçoit, puis le Service le copie dans Horaire.
// ------------------------------------------------------------
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class HoraireRequest {  // ENTRÉE : ce que le client envoie pour un horaire

    @NotNull  // obligatoire
    private DayOfWeek jour;  // ex : MONDAY

    @NotNull  // obligatoire
    private LocalTime debut;  // ex : 09:00

    @NotNull  // obligatoire
    private LocalTime fin;  // ex : 12:00
}
