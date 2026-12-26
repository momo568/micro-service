package org.medicarnet.animal.exceptions;

/** Traduite en 409 par GlobalExceptionHandler. */
public class ConflitException extends RuntimeException {

    public ConflitException(String message) {
        super(message);
    }
}
