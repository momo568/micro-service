import logging
import time

from prometheus_client import Histogram

log = logging.getLogger("acces")


# Meme nom de metrique que les services Spring : une seule requete Prometheus suffit pour tous
DUREE_REQUETES = Histogram("http_server_requests_seconds", "Duree des requetes HTTP",
                           ["application", "method", "uri", "status"])


def trace_id(request):
    """traceId W3C transmis par la Gateway (en-tete traceparent = 00-<traceId>-<spanId>-<flags>)."""
    parties = request.headers.get("traceparent", "").split("-")
    return parties[1] if len(parties) == 4 else "-"


class JournalAccesMiddleware:
    """Journalisation des acces (exigence securite) : qui, quoi, resultat, et traceId pour le tracage."""

    def __init__(self, get_response):
        self.get_response = get_response

    def __call__(self, request):
        debut = time.perf_counter()
        reponse = self.get_response(request)
        if not request.path.startswith("/actuator"):
            log.info("[traceId=%s] %s %s -> %s (utilisateur=%s, role=%s)", trace_id(request), request.method,
                     request.path, reponse.status_code, request.headers.get("X-User-Id", "-"),
                     request.headers.get("X-User-Role", "-"))
            # On garde le modele de l'URL (et non l'URL) pour ne pas creer une metrique par identifiant
            uri = getattr(request.resolver_match, "route", None) or "INCONNU"
            DUREE_REQUETES.labels("ms-proprietaire", request.method, uri, reponse.status_code).observe(
                time.perf_counter() - debut)
        return reponse
