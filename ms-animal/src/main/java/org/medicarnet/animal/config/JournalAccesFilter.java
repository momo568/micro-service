package org.medicarnet.animal.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Journalise qui accede a quoi (exigence de confidentialite du cahier des charges). */
@Component
public class JournalAccesFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("acces");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long debut = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            if (request.getRequestURI().startsWith("/api/")) {
                log.info("{} {} -> {} en {} ms (utilisateur={}, role={})",
                        request.getMethod(), request.getRequestURI(), response.getStatus(),
                        System.currentTimeMillis() - debut,
                        request.getHeader("X-User-Id"), request.getHeader("X-User-Role"));
            }
        }
    }
}
