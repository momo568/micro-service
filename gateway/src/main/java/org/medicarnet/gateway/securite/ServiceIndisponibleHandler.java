package org.medicarnet.gateway.securite;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.TimeoutException;

/**
 * Quand un microservice est en panne (absent d'Eureka, connexion refusee, delai depasse),
 * l'utilisateur recoit un 503 explicite avec un message clair, jamais une erreur technique brute.
 * Les autres erreurs sont laissees au gestionnaire par defaut.
 */
@Component
@Order(-2)
public class ServiceIndisponibleHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger("acces");

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse reponse = exchange.getResponse();
        if (reponse.isCommitted() || !estIndisponibilite(ex)) {
            return Mono.error(ex);
        }
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        String service = "demande";
        if (route != null) {
            service = route.getId();
        }
        String chemin = exchange.getRequest().getURI().getPath();
        log.warn("{} {} -> 503 (service {} indisponible : {})", exchange.getRequest().getMethod(), chemin, service,
                ex.getClass().getSimpleName());

        reponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        reponse.getHeaders().set("Retry-After", "30");
        String corps = String.format(
                "{\"timestamp\":\"%s\",\"status\":503,\"error\":\"Service Unavailable\","
                        + "\"message\":\"Le service %s est temporairement indisponible. Reessayez dans quelques instants.\","
                        + "\"service\":\"%s\",\"path\":\"%s\"}",
                Instant.now(), service, service, chemin);
        DataBuffer tampon = reponse.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return reponse.writeWith(Mono.just(tampon));
    }

    private boolean estIndisponibilite(Throwable ex) {
        Throwable t = ex;
        while (t != null) {
            if (t instanceof NotFoundException || t instanceof ConnectException
                    || t instanceof NoRouteToHostException || t instanceof TimeoutException) {
                return true;
            }
            if (t instanceof ResponseStatusException) {
                int code = ((ResponseStatusException) t).getStatusCode().value();
                if (code == 503 || code == 504) {
                    return true;
                }
            }
            t = t.getCause();
        }
        return false;
    }
}
