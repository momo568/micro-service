# ------------------------------------------------------------
# RÔLE  : noter chaque demande.
# IMAGE : le carnet de visites, comme JournalAccesFilter chez Oumaima.
# ------------------------------------------------------------
import logging  # écrit des messages dans la console
import time  # sert de chrono

from prometheus_client import Histogram  # un compteur de durées pour Prometheus

log = logging.getLogger("acces")  # l'outil qui écrit dans la console


# Meme nom de metrique que les services Spring : une seule requete Prometheus suffit pour tous
# le compteur : combien de demandes, combien de temps ?
DUREE_REQUETES = Histogram("http_server_requests_seconds", "Duree des requetes HTTP",
                           ["application", "method", "uri", "status"])  # on les range par service, verbe, adresse et code


def trace_id(request):  # trouve le numéro de suivi (pour Zipkin)
    """traceId W3C transmis par la Gateway (en-tete traceparent = 00-<traceId>-<spanId>-<flags>)."""
    parties = request.headers.get("traceparent", "").split("-")  # coupe le texte à chaque "-"
    return parties[1] if len(parties) == 4 else "-"  # la 2e partie est le numéro ; sinon on écrit "-"


class JournalAccesMiddleware:  # le carnet de visites
    """Journalisation des acces (exigence securite) : qui, quoi, resultat, et traceId pour le tracage."""

    def __init__(self, get_response):  # lancé une fois au démarrage
        self.get_response = get_response  # garde la suite du trajet

    # ------------------------------------------------------------
    # L'HISTOIRE : Sami fait une demande.
    #   1. on démarre le chrono
    #   2. on le laisse passer
    #   3. on note : qui, quoi, résultat, durée
    # ------------------------------------------------------------
    def __call__(self, request):  # lancée à chaque demande
        debut = time.perf_counter()  # démarre le chrono
        reponse = self.get_response(request)  # la demande continue, puis la réponse revient
        if not request.path.startswith("/actuator"):  # SI ce n'est pas une page de contrôle...
            # ...on écrit une ligne dans la console
            log.info("[traceId=%s] %s %s -> %s (utilisateur=%s, role=%s)", trace_id(request), request.method,
                     # l'adresse, le code, qui
                     request.path, reponse.status_code, request.headers.get("X-User-Id", "-"),
                     request.headers.get("X-User-Role", "-"))  # et son rôle
            # On garde le modele de l'URL (et non l'URL) pour ne pas creer une metrique par identifiant
            # le modèle de l'adresse
            uri = getattr(request.resolver_match, "route", None) or "INCONNU"
            # on ajoute 1 au compteur
            DUREE_REQUETES.labels("ms-proprietaire", request.method, uri, reponse.status_code).observe(
                time.perf_counter() - debut)  # avec la durée
        return reponse  # on renvoie la réponse
