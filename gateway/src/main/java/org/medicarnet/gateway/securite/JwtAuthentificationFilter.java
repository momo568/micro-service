package org.medicarnet.gateway.securite;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;

/**
 * Filtre global de la Gateway :
 * 1. laisse passer les routes publiques (inscription, connexion) ;
 * 2. sinon verifie le JWT (signature HS256, expiration) -> 401 ;
 * 3. verifie le role exige par la route -> 403 ;
 * 4. transmet l'appelant aux microservices dans X-User-Id / X-User-Role (et X-Veterinaire-Id pour un veterinaire) ;
 * 5. journalise chaque acces.
 */
@Component
public class JwtAuthentificationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger("acces");
    public static final String EN_TETE_ID = "X-User-Id";
    public static final String EN_TETE_ROLE = "X-User-Role";
    /** Fiche ms-veterinaire reliee au compte (differente de X-User-Id, qui est l'identifiant du compte) */
    public static final String EN_TETE_VETERINAIRE = "X-Veterinaire-Id";

    private final SecretKey cle;

    /** La cle est fournie par le Config Server (jwt.secret), la meme que dans ms-proprietaire. */
    public JwtAuthentificationFilter(@Value("${jwt.secret}") String secret) {
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest requete = exchange.getRequest();
        HttpMethod methode = requete.getMethod();
        String chemin = requete.getURI().getPath();

        // On supprime toujours les en-tetes d'identite envoyes par le client (anti-usurpation)
        ServerHttpRequest.Builder nettoyee = requete.mutate()
                .headers(h -> { h.remove(EN_TETE_ID); h.remove(EN_TETE_ROLE); h.remove(EN_TETE_VETERINAIRE); });

        // ";" dans un chemin (/api/comptes;x) pourrait contourner les regles de roles : on refuse
        if (chemin.contains(";")) {
            log.warn("{} {} -> 400 (chemin invalide)", methode, chemin);
            return refuser(exchange, HttpStatus.BAD_REQUEST, "Chemin invalide");
        }

        if (ReglesAcces.estPublique(methode, chemin)) {
            log.info("{} {} -> route publique", methode, chemin);
            return chain.filter(exchange.mutate().request(nettoyee.build()).build());
        }

        String autorisation = requete.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (autorisation == null || !autorisation.startsWith("Bearer ")) {
            log.warn("{} {} -> 401 (jeton absent)", methode, chemin);
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Authentification requise : jeton JWT absent");
        }

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(cle).build()
                    .parseSignedClaims(autorisation.substring(7)).getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("{} {} -> 401 (jeton expire)", methode, chemin);
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton JWT expire : reconnectez-vous");
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("{} {} -> 401 (jeton invalide)", methode, chemin);
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton JWT invalide");
        }

        String utilisateur = claims.getSubject();
        String role = claims.get("role", String.class);
        Set<String> rolesExiges = ReglesAcces.rolesExiges(methode, chemin);
        if (!rolesExiges.isEmpty() && !rolesExiges.contains(role)) {
            log.warn("{} {} -> 403 (utilisateur={}, role={}, exige={})", methode, chemin, utilisateur, role, rolesExiges);
            return refuser(exchange, HttpStatus.FORBIDDEN, "Acces refuse : role " + role + " non autorise");
        }

        log.info("{} {} -> autorise (utilisateur={}, role={})", methode, chemin, utilisateur, role);
        if (role == null) {
            role = "";
        }
        nettoyee.header(EN_TETE_ID, utilisateur);
        nettoyee.header(EN_TETE_ROLE, role);
        Object veterinaireId = claims.get("veterinaireId");
        if (veterinaireId != null) {
            nettoyee.header(EN_TETE_VETERINAIRE, veterinaireId.toString());
        }
        return chain.filter(exchange.mutate().request(nettoyee.build()).build());
    }

    private Mono<Void> refuser(ServerWebExchange exchange, HttpStatus statut, String message) {
        ServerHttpResponse reponse = exchange.getResponse();
        reponse.setStatusCode(statut);
        reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String corps = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                Instant.now(), statut.value(), statut.getReasonPhrase(), message,
                exchange.getRequest().getURI().getPath());
        DataBuffer tampon = reponse.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return reponse.writeWith(Mono.just(tampon));
    }

    /** Avant le routage (load balancing) */
    @Override
    public int getOrder() {
        return -100;
    }
}
