package org.medicarnet.animal.exceptions;

import org.medicarnet.animal.dto.ErreurResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

/** Format d'erreur commun a tous les microservices ; jamais de trace technique vers l'utilisateur. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurResponse> introuvable(RessourceIntrouvableException ex) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<ErreurResponse> accesRefuse(AccesRefuseException ex) {
        return reponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<ErreurResponse> conflit(ConflitException ex) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DonneesInvalidesException.class)
    public ResponseEntity<ErreurResponse> invalide(DonneesInvalidesException ex) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Filet de securite : deux creations simultanees avec la meme identification. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErreurResponse> contrainteBase(DataIntegrityViolationException ex) {
        log.warn("Contrainte de base violee", ex);
        return reponse(HttpStatus.CONFLICT, "Ces donnees sont en conflit avec un enregistrement existant");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> validation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return reponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurResponse> jsonIllisible(HttpMessageNotReadableException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Corps JSON invalide (verifier les dates AAAA-MM-JJ, l'espece et le sexe)");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurResponse> typeInvalide(MethodArgumentTypeMismatchException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Valeur invalide pour " + ex.getName());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErreurResponse> parametreManquant(MissingServletRequestParameterException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Parametre obligatoire : " + ex.getParameterName());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErreurResponse> cheminInconnu(NoResourceFoundException ex) {
        return reponse(HttpStatus.NOT_FOUND, "Chemin inconnu");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErreurResponse> methodeInterdite(HttpRequestMethodNotSupportedException ex) {
        return reponse(HttpStatus.METHOD_NOT_ALLOWED, "Methode " + ex.getMethod() + " non autorisee");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErreurResponse> inattendue(Exception ex) {
        log.error("Erreur inattendue", ex);
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue, reessayez plus tard");
    }

    private ResponseEntity<ErreurResponse> reponse(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(new ErreurResponse(
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), statut.value(), statut.getReasonPhrase(), message));
    }
}
