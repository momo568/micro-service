package org.medicarnet.veterinaire.web;  // le dossier où se trouve cette classe

import jakarta.servlet.FilterChain;  // la suite du trajet de la demande
import jakarta.servlet.ServletException;  // erreur possible du serveur web
import jakarta.servlet.http.HttpServletRequest;  // la demande qui arrive
import jakarta.servlet.http.HttpServletResponse;  // la réponse qui part
import org.slf4j.Logger;  // écrit des messages dans la console
import org.slf4j.LoggerFactory;  // fabrique le Logger
import org.springframework.stereotype.Component;  // classe créée par Spring
import org.springframework.web.filter.OncePerRequestFilter;  // filtre lancé une fois par demande

import java.io.IOException;  // erreur de lecture ou d'écriture

// ------------------------------------------------------------
// RÔLE  : noter chaque demande dans la console.
// IMAGE : le carnet de visites à l'accueil.
// EXEMPLE: GET /api/veterinaires/1 -> 200 en 15 ms
// ------------------------------------------------------------
/** Journalisation des acces : le traceId de la requete apparait automatiquement dans chaque ligne. */
@Component  // Spring crée cet objet et le garde prêt
public class JournalAccesFilter extends OncePerRequestFilter {  // le carnet de visites : note chaque demande

    private static final Logger log = LoggerFactory.getLogger("acces");  // l'outil qui écrit dans la console

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : à l'accueil, on note chaque visite dans un carnet.
    //   1. Sami arrive        -> on regarde l'heure
    //   2. il fait sa demande -> on le laisse passer
    //   3. il repart          -> on note : qui, quoi, résultat, durée
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Override  // on remplace la méthode de la classe mère
    // lancée à chaque demande
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {  // erreurs possibles
        long debut = System.currentTimeMillis();  // démarre le chrono
        chaine.doFilter(requete, reponse);  // laisse la demande continuer vers le controller
        if (!requete.getRequestURI().startsWith("/actuator")) {  // SI ce n'est pas une page de contrôle...
            // écrit la ligne ; chaque {} est remplacé par une valeur : verbe, adresse...
            log.info("{} {} -> {} en {} ms (utilisateur={}, role={})", requete.getMethod(), requete.getRequestURI(),
                    reponse.getStatus(), System.currentTimeMillis() - debut,  // le code (200, 404...) et la durée
                    // qui a fait la demande, et son rôle
                    valeur(requete.getHeader("X-User-Id")), valeur(requete.getHeader("X-User-Role")));
        }
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    //   Cas 1 : on connaît la personne  -> on écrit son numéro
    //   Cas 2 : on ne la connaît pas    -> on écrit "-"
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    private static String valeur(String v) {  // petite aide pour l'affichage
        return v == null ? "-" : v;  // rien ? on écrit "-", sinon la valeur
    }
}
