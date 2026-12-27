package org.medicarnet.gateway.securite;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.net.ConnectException;
import java.net.NoRouteToHostException;

import static org.junit.jupiter.api.Assertions.*;

/** Un service en panne donne toujours un 503, jamais un 500. */
class ServiceIndisponibleHandlerTest {

    private final ServiceIndisponibleHandler handler = new ServiceIndisponibleHandler();

    private HttpStatus codePour(Throwable erreur) {
        MockServerWebExchange echange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/veterinaires"));
        handler.handle(echange, erreur).block();
        return (HttpStatus) echange.getResponse().getStatusCode();
    }

    @Test
    void connexionRefuseeDonne503() {
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, codePour(new ConnectException("refus")));
    }

    @Test
    void machineDisparueDonne503() {
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, codePour(new RuntimeException(new NoRouteToHostException())));
    }

    @Test
    void uneAutreErreurNEstPasCachee() {
        assertThrows(IllegalStateException.class, () -> codePour(new IllegalStateException("bug")));
    }
}
