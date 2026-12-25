package org.medicarnet.veterinaire.exceptions;  // le dossier où se trouve cette classe

// ------------------------------------------------------------
// RÔLE  : une erreur avec un nom clair.
// LIEN  : lancée avec throw, attrapée par GlobalExceptionHandler.
// ------------------------------------------------------------
public class RessourceIntrouvableException extends RuntimeException {  // une erreur Java -> code 404 (introuvable)
    public RessourceIntrouvableException(String message) {  // constructeur : reçoit le message
        super(message);  // garde le message de l'erreur
    }
}
