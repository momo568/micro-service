package org.medicarnet.animal.exceptions;

/** Traduite en 400 par GlobalExceptionHandler. */
public class DonneesInvalidesException extends RuntimeException {

    public DonneesInvalidesException(String message) {
        super(message);
    }
}
