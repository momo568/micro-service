package org.medicarnet.animal.exceptions;

/** Traduite en 404 par GlobalExceptionHandler. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
