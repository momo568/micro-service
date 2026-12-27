package org.medicarnet.veterinaire.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Journalisation des acces : le traceId de la requete apparait automatiquement dans chaque ligne. */
@Component
public class JournalAccesFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("acces");

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        long debut = System.currentTimeMillis();
        chaine.doFilter(requete, reponse);
        if (!requete.getRequestURI().startsWith("/actuator")) {
            log.info("{} {} -> {} en {} ms (utilisateur={}, role={})", requete.getMethod(), requete.getRequestURI(),
                    reponse.getStatus(), System.currentTimeMillis() - debut,
                    valeur(requete.getHeader("X-User-Id")), valeur(requete.getHeader("X-User-Role")));
        }
    }

    private static String valeur(String v) {
        return v == null ? "-" : v;
    }
}
