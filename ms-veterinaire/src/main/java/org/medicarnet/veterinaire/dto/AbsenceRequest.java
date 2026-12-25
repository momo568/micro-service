package org.medicarnet.veterinaire.dto;  // le dossier où se trouve cette classe

import jakarta.validation.constraints.NotNull;  // valeur obligatoire
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.LocalDateTime;  // une date + une heure

// ------------------------------------------------------------
// RÔLE  : ce que le client envoie pour ajouter ou modifier une absence.
// HISTOIRE : Ines envoie : du 30 décembre 00:00 au 31 décembre 00:00, Formation.
// IMAGE : un formulaire avec 2 cases obligatoires et 1 facultative.
// LIEN  : le Controller le reçoit, puis le Service le copie dans Absence.
// ------------------------------------------------------------
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class AbsenceRequest {  // ENTRÉE : ce que le client envoie pour une absence

    @NotNull  // obligatoire
    private LocalDateTime debut;  // début de l'absence

    @NotNull  // obligatoire
    private LocalDateTime fin;  // fin de l'absence

    private String motif;  // la raison (facultatif : pas d'annotation)
}
