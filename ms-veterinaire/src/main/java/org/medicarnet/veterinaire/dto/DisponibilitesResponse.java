package org.medicarnet.veterinaire.dto;  // le dossier où se trouve cette classe

import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.time.LocalDate;  // une date : 28/12/2026
import java.util.List;  // une liste

// ------------------------------------------------------------
// RÔLE  : la réponse à la question "Quand ce docteur est-il libre ?".
// HISTOIRE : "Dr 1, le 28 décembre, 30 minutes, libre à 09:00, 09:30... 14 créneaux."
// IMAGE : l'écran du cinéma avec toutes les séances du jour.
// LIEN  : créée par VeterinaireService ; ms-rendezvous pourra la lire.
// ------------------------------------------------------------
/** Une liste vide signifie qu'aucun creneau n'est disponible ce jour-la. */
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class DisponibilitesResponse {  // SORTIE : la réponse "quand ce docteur est-il libre ?"

    private Long veterinaireId;  // QUEL docteur ?
    private LocalDate date;  // QUEL jour ?
    private int dureeCreneauMinutes;  // COMBIEN DE TEMPS dure un rendez-vous ? (30)
    private List<Creneau> creneaux;  // QUELLES HEURES sont libres ?
    private String message;  // une phrase pour résumer
}
