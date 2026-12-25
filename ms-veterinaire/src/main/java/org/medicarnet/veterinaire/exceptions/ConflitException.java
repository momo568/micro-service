package org.medicarnet.veterinaire.exceptions;  // le dossier où se trouve cette classe

// ------------------------------------------------------------
// RÔLE  : une erreur avec un nom clair.
// LIEN  : lancée avec throw, attrapée par GlobalExceptionHandler.
// ------------------------------------------------------------
public class ConflitException extends RuntimeException {  // une erreur Java -> code 409 (conflit (déjà pris, chevauchement))
    public ConflitException(String message) {  // constructeur : reçoit le message
        super(message);  // garde le message de l'erreur
    }
}
