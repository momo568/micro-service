package org.medicarnet.gateway.securite;  // le dossier où se trouve cette classe

import org.slf4j.Logger;  // écrit des messages dans la console
import org.slf4j.LoggerFactory;  // fabrique le Logger
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;  // le modèle d'une classe qui attrape les erreurs
import org.springframework.cloud.gateway.route.Route;  // une route de la Gateway
import org.springframework.cloud.gateway.support.NotFoundException;  // erreur : service absent d'Eureka
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;  // donne accès à la route utilisée
import org.springframework.core.annotation.Order;  // choisit l'ordre
import org.springframework.core.io.buffer.DataBuffer;  // un paquet d'octets (le texte à envoyer)
import org.springframework.http.HttpStatus;  // les codes HTTP
import org.springframework.http.MediaType;  // le type de contenu, ex : JSON
import org.springframework.http.server.reactive.ServerHttpResponse;  // la réponse qui part
import org.springframework.stereotype.Component;  // classe créée par Spring
import org.springframework.web.server.ResponseStatusException;  // erreur qui contient un code HTTP
import org.springframework.web.server.ServerWebExchange;  // la demande ET la réponse ensemble
import reactor.core.publisher.Mono;  // une réponse qui arrivera plus tard

import java.net.ConnectException;  // erreur : connexion refusée
import java.net.NoRouteToHostException;  // erreur : la machine du service n'existe plus
import java.nio.charset.StandardCharsets;  // UTF-8 : pour écrire les lettres correctement
import java.time.Instant;  // l'heure exacte maintenant
import java.util.concurrent.TimeoutException;  // erreur : trop long à répondre

// ------------------------------------------------------------
// RÔLE  : répondre proprement quand un service est en panne.
// IMAGE : la personne à l'accueil qui dit "ce bureau est fermé, revenez plus tard".
// HISTOIRE : Sami demande les docteurs, mais ms-veterinaire est éteint.
//   Cas 1 : sans cette classe -> Sami voit une erreur incompréhensible
//   Cas 2 : avec cette classe -> 503 "Le service est temporairement indisponible"
// ASTUCE : 503 = le service est fermé pour le moment.
// ------------------------------------------------------------
/**
 * Quand un microservice est en panne (absent d'Eureka, connexion refusee, delai depasse),
 * l'utilisateur recoit un 503 explicite avec un message clair, jamais une erreur technique brute.
 * Les autres erreurs sont laissees au gestionnaire par defaut.
 */
@Component  // Spring crée cet objet et le garde prêt
@Order(-2)  // passe avant le gestionnaire d'erreurs normal
// celui qui explique les pannes
public class ServiceIndisponibleHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger("acces");  // l'outil qui écrit dans la console

    @Override  // on remplace la méthode de l'interface
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {  // lancée quand une erreur arrive
        ServerHttpResponse reponse = exchange.getResponse();  // la réponse à envoyer
        if (reponse.isCommitted() || !estIndisponibilite(ex)) {  // SI la réponse est déjà partie, OU ce n'est pas une panne...
            return Mono.error(ex);  // ...ALORS on laisse le gestionnaire normal s'en occuper
        }
        // quelle route était utilisée ?
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        String service = "demande";  // nom par défaut
        if (route != null) {  // SI on connaît la route...
            service = route.getId();  // ...ALORS on prend son nom, ex : ms-veterinaire
        }
        String chemin = exchange.getRequest().getURI().getPath();  // l'adresse demandée
        // on note la panne dans la console
        log.warn("{} {} -> 503 (service {} indisponible : {})", exchange.getRequest().getMethod(), chemin, service,
                ex.getClass().getSimpleName());  // avec le nom de l'erreur

        reponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);  // code 503
        reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);  // on répond en JSON
        reponse.getHeaders().set("Retry-After", "30");  // "réessayez dans 30 secondes"
        String corps = String.format(  // on écrit le texte de la réponse
                // heure, code, erreur
                "{\"timestamp\":\"%s\",\"status\":503,\"error\":\"Service Unavailable\","
                        // la phrase pour Sami
                        + "\"message\":\"Le service %s est temporairement indisponible. Reessayez dans quelques instants.\","
                        + "\"service\":\"%s\",\"path\":\"%s\"}",  // le service et l'adresse
                Instant.now(), service, service, chemin);  // les valeurs qui remplacent les %s
        // transforme le texte en octets
        DataBuffer tampon = reponse.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return reponse.writeWith(Mono.just(tampon));  // envoie la réponse
    }

    // ------------------------------------------------------------
    // L'HISTOIRE : une erreur peut en cacher une autre, comme des poupées russes.
    //   On ouvre chaque poupée jusqu'à la dernière.
    //   Cas 1 : on trouve une panne      -> true
    //   Cas 2 : on ne trouve rien        -> false
    // ------------------------------------------------------------
    private boolean estIndisponibilite(Throwable ex) {  // est-ce une panne de service ?
        Throwable t = ex;  // on commence par la première erreur
        while (t != null) {  // TANT QU'il reste une erreur à regarder
            // SI absent d'Eureka, OU connexion refusée, OU machine disparue, OU trop long...
            if (t instanceof NotFoundException || t instanceof ConnectException
                    || t instanceof NoRouteToHostException || t instanceof TimeoutException) {
                return true;  // ...ALORS oui, c'est une panne
            }
            if (t instanceof ResponseStatusException) {  // SI l'erreur contient un code HTTP...
                // ...on lit ce code
                int code = ((ResponseStatusException) t).getStatusCode().value();
                if (code == 503 || code == 504) {  // SI c'est 503 (indisponible) ou 504 (trop long)...
                    return true;  // ...ALORS oui, c'est une panne
                }
            }
            t = t.getCause();  // on passe à l'erreur cachée dedans
        }
        return false;  // rien trouvé : ce n'est pas une panne
    }
}
