package org.medicarnet.veterinaire.exceptions;  // le dossier où se trouve cette classe

// ------------------------------------------------------------
// RÔLE  : une erreur avec un nom clair.
// LIEN  : lancée avec throw, attrapée par GlobalExceptionHandler.
// ------------------------------------------------------------
/** L'utilisateur est connu mais n'a pas le droit de faire cette action -> 403. */
public class AccesRefuseException extends RuntimeException {  // une erreur Java -> code 403 (pas le droit)
    public AccesRefuseException(String message) {  // constructeur : reçoit le message
        super(message);  // garde le message de l'erreur
    }
}
