package org.medicarnet.gateway.securite;  // le dossier où se trouve cette classe

import io.jsonwebtoken.Claims;  // le contenu du badge (qui, rôle...)
import io.jsonwebtoken.ExpiredJwtException;  // erreur : badge trop vieux
import io.jsonwebtoken.JwtException;  // erreur : badge faux
import io.jsonwebtoken.Jwts;  // l'outil qui lit les badges JWT
import io.jsonwebtoken.security.Keys;  // fabrique la clé à partir du texte secret
import org.slf4j.Logger;  // écrit des messages dans la console
import org.slf4j.LoggerFactory;  // fabrique le Logger
import org.springframework.beans.factory.annotation.Value;  // lit un réglage (Config Server)
import org.springframework.cloud.gateway.filter.GatewayFilterChain;  // la suite du trajet de la demande
import org.springframework.cloud.gateway.filter.GlobalFilter;  // un filtre lancé pour TOUTES les demandes
import org.springframework.core.Ordered;  // permet de choisir l'ordre des filtres
import org.springframework.core.io.buffer.DataBuffer;  // un paquet d'octets (le texte à envoyer)
import org.springframework.http.HttpHeaders;  // les noms des en-têtes, ex : Authorization
import org.springframework.http.HttpMethod;  // GET, POST, PUT, DELETE
import org.springframework.http.HttpStatus;  // les codes HTTP : 400, 401, 403...
import org.springframework.http.MediaType;  // le type de contenu, ex : JSON
import org.springframework.http.server.reactive.ServerHttpRequest;  // la demande qui arrive
import org.springframework.http.server.reactive.ServerHttpResponse;  // la réponse qui part
import org.springframework.stereotype.Component;  // classe créée par Spring
import org.springframework.web.server.ServerWebExchange;  // la demande ET la réponse ensemble
import reactor.core.publisher.Mono;  // une réponse qui arrivera plus tard (sans bloquer)

import javax.crypto.SecretKey;  // le type d'une clé secrète
import java.nio.charset.StandardCharsets;  // UTF-8 : pour écrire les lettres correctement
import java.time.Instant;  // l'heure exacte maintenant
import java.util.Set;  // un ensemble de valeurs

// ------------------------------------------------------------
// RÔLE  : vérifier le badge (JWT) de chaque demande.
// IMAGE : le vigile à la porte de la clinique.
// HISTOIRE : Sami veut entrer.
//   Cas 1 : il vient s'inscrire ou se connecter -> il passe sans badge
//   Cas 2 : il n'a pas de badge                 -> 401 "Qui es-tu ?"
//   Cas 3 : son badge est faux ou trop vieux    -> 401
//   Cas 4 : bon badge, mais mauvais rôle        -> 403 "Tu n'as pas le droit"
//   Cas 5 : tout est bon                        -> il passe, avec des étiquettes
// ASTUCE : 401 = je ne te connais pas. 403 = je te connais, mais c'est non.
// ------------------------------------------------------------
/**
 * Filtre global de la Gateway :
 * 1. laisse passer les routes publiques (inscription, connexion) ;
 * 2. sinon verifie le JWT (signature HS256, expiration) -> 401 ;
 * 3. verifie le role exige par la route -> 403 ;
 * 4. transmet l'appelant aux microservices dans X-User-Id / X-User-Role (et X-Veterinaire-Id pour un veterinaire) ;
 * 5. journalise chaque acces.
 */
@Component  // Spring crée cet objet et le garde prêt
// le vigile ; GlobalFilter = pour toutes les demandes
public class JwtAuthentificationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger("acces");  // l'outil qui écrit dans la console
    public static final String EN_TETE_ID = "X-User-Id";  // étiquette 1 : le numéro du compte
    public static final String EN_TETE_ROLE = "X-User-Role";  // étiquette 2 : son rôle
    /** Fiche ms-veterinaire reliee au compte (differente de X-User-Id, qui est l'identifiant du compte) */
    public static final String EN_TETE_VETERINAIRE = "X-Veterinaire-Id";  // étiquette 3 : le numéro de la fiche du docteur (chez Oumaima)

    private final SecretKey cle;  // la clé secrète qui sert à vérifier les badges

    /** La cle est fournie par le Config Server (jwt.secret), la meme que dans ms-proprietaire. */
    // @Value lit jwt.secret, donné par le Config Server
    public JwtAuthentificationFilter(@Value("${jwt.secret}") String secret) {
        // transforme le texte secret en vraie clé
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override  // on remplace la méthode de l'interface
    // lancée à chaque demande
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest requete = exchange.getRequest();  // la demande de Sami
        HttpMethod methode = requete.getMethod();  // le verbe : GET, POST...
        String chemin = requete.getURI().getPath();  // l'adresse, ex : /api/veterinaires

        // On supprime toujours les en-tetes d'identite envoyes par le client (anti-usurpation)
        ServerHttpRequest.Builder nettoyee = requete.mutate()  // on prépare une copie de la demande...
                // ...SANS les étiquettes : Sami pourrait en écrire de fausses
                .headers(h -> { h.remove(EN_TETE_ID); h.remove(EN_TETE_ROLE); h.remove(EN_TETE_VETERINAIRE); });

        // ";" dans un chemin (/api/comptes;x) pourrait contourner les regles de roles : on refuse
        if (chemin.contains(";")) {  // SI l'adresse contient un ";"...
            log.warn("{} {} -> 400 (chemin invalide)", methode, chemin);  // on le note dans la console
            // ...ALORS 400 : adresse refusée
            return refuser(exchange, HttpStatus.BAD_REQUEST, "Chemin invalide");
        }

        if (ReglesAcces.estPublique(methode, chemin)) {  // SI la route est publique (inscription, connexion)...
            log.info("{} {} -> route publique", methode, chemin);  // on le note
            // ...ALORS il passe sans badge
            return chain.filter(exchange.mutate().request(nettoyee.build()).build());
        }

        // on cherche le badge dans l'en-tête Authorization
        String autorisation = requete.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        // SI pas de badge, ou s'il ne commence pas par "Bearer "...
        if (autorisation == null || !autorisation.startsWith("Bearer ")) {
            log.warn("{} {} -> 401 (jeton absent)", methode, chemin);  // on le note
            // ...ALORS 401
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Authentification requise : jeton JWT absent");
        }

        Claims claims;  // ici on mettra le contenu du badge
        try {  // on essaie de lire le badge
            claims = Jwts.parser().verifyWith(cle).build()  // vérifie la signature avec la clé
                    // substring(7) enlève les 7 lettres "Bearer "
                    .parseSignedClaims(autorisation.substring(7)).getPayload();
        } catch (ExpiredJwtException e) {  // SI le badge est trop vieux (plus de 60 minutes)...
            log.warn("{} {} -> 401 (jeton expire)", methode, chemin);  // on le note
            // ...ALORS 401 : reconnectez-vous
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton JWT expire : reconnectez-vous");
        } catch (JwtException | IllegalArgumentException e) {  // SI le badge est faux ou abîmé...
            log.warn("{} {} -> 401 (jeton invalide)", methode, chemin);  // on le note
            // ...ALORS 401
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton JWT invalide");
        }

        String utilisateur = claims.getSubject();  // QUI est-ce ? (le numéro du compte)
        String role = claims.get("role", String.class);  // QUEL est son rôle ?
        // quels rôles sont autorisés ici ? (l'affiche ReglesAcces)
        Set<String> rolesExiges = ReglesAcces.rolesExiges(methode, chemin);
        if (!rolesExiges.isEmpty() && !rolesExiges.contains(role)) {  // SI il y a une règle ET que son rôle n'est pas dedans...
            // on le note
            log.warn("{} {} -> 403 (utilisateur={}, role={}, exige={})", methode, chemin, utilisateur, role, rolesExiges);
            // ...ALORS 403
            return refuser(exchange, HttpStatus.FORBIDDEN, "Acces refuse : role " + role + " non autorise");
        }

        // tout est bon, on le note
        log.info("{} {} -> autorise (utilisateur={}, role={})", methode, chemin, utilisateur, role);
        if (role == null) {  // SI le badge n'a pas de rôle...
            role = "";  // ...ALORS on met un texte vide
        }
        nettoyee.header(EN_TETE_ID, utilisateur);  // on colle l'étiquette : son numéro
        nettoyee.header(EN_TETE_ROLE, role);  // on colle l'étiquette : son rôle
        Object veterinaireId = claims.get("veterinaireId");  // la fiche du docteur, si c'est un docteur
        if (veterinaireId != null) {  // SI c'est un docteur...
            // ...ALORS on colle son numéro de fiche (lu par ControleAcces d'Oumaima)
            nettoyee.header(EN_TETE_VETERINAIRE, veterinaireId.toString());
        }
        // il passe : la demande va vers le bon service
        return chain.filter(exchange.mutate().request(nettoyee.build()).build());
    }

    // ------------------------------------------------------------
    // L'HISTOIRE : le vigile dit non, mais poliment.
    //   Il répond avec un code (400, 401, 403) et une phrase claire en JSON.
    // ------------------------------------------------------------
    // fabrique la réponse "non"
    private Mono<Void> refuser(ServerWebExchange exchange, HttpStatus statut, String message) {
        ServerHttpResponse reponse = exchange.getResponse();  // la réponse à envoyer
        reponse.setStatusCode(statut);  // le code : 400, 401 ou 403
        reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);  // on répond en JSON
        String corps = String.format(  // on écrit le texte ; chaque %s est remplacé par une valeur
                // le modèle : heure, code, erreur, message, adresse
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                // les valeurs, dans le même ordre
                Instant.now(), statut.value(), statut.getReasonPhrase(), message,
                exchange.getRequest().getURI().getPath());  // la dernière valeur : l'adresse demandée
        // transforme le texte en octets
        DataBuffer tampon = reponse.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return reponse.writeWith(Mono.just(tampon));  // envoie la réponse
    }

    /** Avant le routage (load balancing) */
    @Override  // on remplace la méthode de l'interface
    public int getOrder() {  // à quel moment ce filtre travaille-t-il ?
        return -100;  // petit nombre = très tôt, avant d'envoyer la demande au service
    }
}
