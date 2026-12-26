package org.medicarnet.gateway.securite;  // le dossier où se trouve cette classe

import org.junit.jupiter.api.Test;  // indique une méthode de test
import org.springframework.http.HttpStatus;  // les codes HTTP
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;  // une fausse demande
import org.springframework.mock.web.server.MockServerWebExchange;  // une fausse demande ET sa réponse

import java.net.ConnectException;  // erreur : connexion refusée
import java.net.NoRouteToHostException;  // erreur : la machine du service n'existe plus

import static org.junit.jupiter.api.Assertions.*;  // assertEquals, assertThrows... : vérifient un résultat

// ------------------------------------------------------------
// RÔLE  : l'examen de ServiceIndisponibleHandler (3 tests).
// ASTUCE : une panne -> 503. Une autre erreur -> on ne la cache pas.
// ------------------------------------------------------------
/** Un service en panne donne toujours un 503, jamais un 500. */
class ServiceIndisponibleHandlerTest {  // la classe de test

    private final ServiceIndisponibleHandler handler = new ServiceIndisponibleHandler();  // l'objet à tester

    // envoie une erreur au handler, puis renvoie le code HTTP reçu par le client
    private HttpStatus codePour(Throwable erreur) {
        MockServerWebExchange echange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/veterinaires"));
        handler.handle(echange, erreur).block();  // block() = attendre la fin
        return (HttpStatus) echange.getResponse().getStatusCode();
    }

    @Test  // c'est un test
    void connexionRefuseeDonne503() {  // le service est éteint
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, codePour(new ConnectException("refus")));
    }

    @Test  // c'est un test
    void machineDisparueDonne503() {  // le conteneur vient de s'arrêter (avant : 500)
        // l'erreur est cachée dans une autre, comme dans la vraie vie
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, codePour(new RuntimeException(new NoRouteToHostException())));
    }

    @Test  // c'est un test
    void uneAutreErreurNEstPasCachee() {  // un bug n'est pas une panne
        assertThrows(IllegalStateException.class, () -> codePour(new IllegalStateException("bug")));
    }
}
