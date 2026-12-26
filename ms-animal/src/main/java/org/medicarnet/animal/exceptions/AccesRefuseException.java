package org.medicarnet.animal.exceptions;

/** Traduite en 403 par GlobalExceptionHandler. */
public class AccesRefuseException extends RuntimeException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
