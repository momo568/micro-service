package org.medicarnet.veterinaire.exceptions;  // le dossier où se trouve cette classe

import org.springframework.http.HttpStatus;  // les codes HTTP : 200, 201, 404...
import org.springframework.http.ResponseEntity;  // une réponse complète : code + contenu
import org.springframework.http.converter.HttpMessageNotReadableException;  // erreur : JSON mal écrit
import org.springframework.validation.FieldError;  // une erreur sur un champ
import org.springframework.web.bind.MethodArgumentNotValidException;  // erreur : une règle @NotBlank, @Email... est cassée
import org.springframework.web.bind.annotation.ExceptionHandler;  // attrape une erreur
import org.springframework.web.bind.annotation.RestControllerAdvice;  // surveille tous les controllers
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;  // erreur : mauvais type (ex : date=abc)

import java.time.LocalDateTime;  // une date + une heure
import java.util.ArrayList;  // une liste modifiable
import java.util.LinkedHashMap;  // un dictionnaire qui garde l'ordre
import java.util.List;  // une liste
import java.util.Map;  // un dictionnaire : clé -> valeur

// ------------------------------------------------------------
// RÔLE  : transformer les erreurs Java en réponses claires (400, 403, 404, 409).
// IMAGE : l'accueil qui explique le problème avec des mots simples.
// LIEN  : le Service lance l'erreur (throw), cette classe l'attrape.
// ------------------------------------------------------------
/** Transforme les erreurs en messages JSON clairs (jamais une trace technique brute). */
@RestControllerAdvice  // surveille tous les controllers et attrape leurs erreurs
public class GlobalExceptionHandler {  // transforme chaque erreur en réponse claire

    // L'HISTOIRE : Sami demande le docteur 999, qui n'existe pas -> 404
    @ExceptionHandler(RessourceIntrouvableException.class)  // si cette erreur arrive...
    public ResponseEntity<Map<String, Object>> introuvable(RessourceIntrouvableException e) {  // ...cette méthode répond
        return erreur(HttpStatus.NOT_FOUND, e.getMessage());  // 404 = introuvable
    }

    // L'HISTOIRE : l'admin donne à Leila le numéro d'ordre d'Amira -> 409
    @ExceptionHandler(ConflitException.class)  // si cette erreur arrive...
    public ResponseEntity<Map<String, Object>> conflit(ConflitException e) {  // ...cette méthode répond
        return erreur(HttpStatus.CONFLICT, e.getMessage());  // 409 = conflit (déjà pris, chevauchement)
    }

    // L'HISTOIRE : Karim veut changer le planning d'Amira -> 403
    @ExceptionHandler(AccesRefuseException.class)  // si cette erreur arrive...
    public ResponseEntity<Map<String, Object>> interdit(AccesRefuseException e) {  // ...cette méthode répond
        return erreur(HttpStatus.FORBIDDEN, e.getMessage());  // 403 = pas le droit
    }

    // L'HISTOIRE : un horaire de 13:00 à 11:00 (à l'envers) -> 400
    @ExceptionHandler(DonneeInvalideException.class)  // si cette erreur arrive...
    public ResponseEntity<Map<String, Object>> invalide(DonneeInvalideException e) {  // ...cette méthode répond
        return erreur(HttpStatus.BAD_REQUEST, e.getMessage());  // 400 = donnée fausse
    }

    // L'HISTOIRE : l'admin oublie le nom et écrit un faux email -> 400 avec la liste des erreurs
    @ExceptionHandler(MethodArgumentNotValidException.class)  // si cette erreur arrive...
    // une règle @NotBlank, @NotNull ou @Email est cassée
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        List<String> details = new ArrayList<>();  // liste des champs faux
        for (FieldError f : e.getBindingResult().getFieldErrors()) {  // pour chaque champ faux
            details.add(f.getField() + " : " + f.getDefaultMessage());  // ex : "nom : ne doit pas être vide"
        }
        return erreur(HttpStatus.BAD_REQUEST, "Donnees invalides - " + String.join(", ", details));  // 400 + tous les détails
    }

    // L'HISTOIRE : Sami écrit date=abc au lieu de date=2026-12-28 -> 400
    // si une de ces deux erreurs arrive...
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> format(Exception e) {  // JSON ou date mal écrits
        return erreur(HttpStatus.BAD_REQUEST, "Format de requete invalide (dates : AAAA-MM-JJ, heures : HH:mm)");  // 400
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : on remplit la même feuille d'explication pour chaque erreur.
    //   Quand ? Quel code ? Quel nom ? Quelle explication ?
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    private ResponseEntity<Map<String, Object>> erreur(HttpStatus status, String message) {  // fabrique la réponse d'erreur
        Map<String, Object> body = new LinkedHashMap<>();  // le contenu du JSON
        body.put("timestamp", LocalDateTime.now().toString());  // quand ?
        body.put("status", status.value());  // le code, ex : 404
        body.put("error", status.getReasonPhrase());  // le nom du code, ex : Not Found
        body.put("message", message);  // l'explication
        return ResponseEntity.status(status).body(body);  // envoie le code + le JSON
    }
}
