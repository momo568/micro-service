package org.medicarnet.veterinaire.exceptions;

/** L'utilisateur est connu mais n'a pas le droit de faire cette action -> 403. */
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException(String message) {
        super(message);
    }
}
