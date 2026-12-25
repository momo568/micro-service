package org.medicarnet.veterinaire.dto;  // le dossier où se trouve cette classe

import jakarta.validation.Valid;  // déclenche la vérification des données
import jakarta.validation.constraints.Email;  // vérifie la forme d'un email
import jakarta.validation.constraints.NotBlank;  // texte obligatoire (pas vide)
import lombok.*;  // Lombok : écrit les get, set et constructeurs à notre place

import java.util.List;  // une liste

// ------------------------------------------------------------
// RÔLE  : ce que le client envoie pour créer un docteur. Ce n'est PAS une table.
// HISTOIRE : l'admin remplit : Leila, NAC, ORD-1004, son email. Une case oubliée -> erreur 400.
// IMAGE : un formulaire à remplir. L'id n'y est pas : c'est la base qui le donne.
// LIEN  : le Controller le reçoit, puis le Service le copie dans Veterinaire.
// ------------------------------------------------------------
@Getter  // crée les méthodes get (lire)
@Setter  // crée les méthodes set (modifier)
@NoArgsConstructor  // crée un constructeur vide
@AllArgsConstructor  // crée un constructeur avec tous les champs
@ToString  // permet d'afficher l'objet en texte
public class VeterinaireRequest {  // ENTRÉE : ce que le client envoie pour créer un docteur

    @NotBlank  // obligatoire : ni vide, ni seulement des espaces
    private String nom;  // ex : Ben Salah

    @NotBlank  // obligatoire : ni vide, ni seulement des espaces
    private String prenom;  // ex : Amira

    @NotBlank  // obligatoire : ni vide, ni seulement des espaces
    private String specialite;  // ex : CANINE

    @NotBlank  // obligatoire : ni vide, ni seulement des espaces
    private String numeroOrdre;  // ex : ORD-1001

    @NotBlank  // obligatoire : ni vide, ni seulement des espaces
    @Email  // doit avoir la forme d'un email
    private String email;  // ex : amira@medicarnet.tn

    private List<@Valid HoraireRequest> horaires;  // facultatif ; chaque horaire de la liste est vérifié
}
