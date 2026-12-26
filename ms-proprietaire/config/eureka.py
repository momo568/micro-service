# ------------------------------------------------------------
# RÔLE  : inscrire ms-proprietaire dans l'annuaire Eureka d'Oumaima.
# IMAGE : Mahmoud écrit son nom dans l'annuaire.
#   Cas 1 : Eureka est allumé -> il est inscrit, la Gateway le trouve
#   Cas 2 : Eureka est éteint -> il continue, mais la Gateway ne le trouve pas
# POURQUOI ce fichier ? Spring s'inscrit tout seul. Django a besoin de ce code.
# ------------------------------------------------------------
"""Enregistrement de ms-proprietaire (Django) dans Eureka, comme un client Spring.

La Gateway le retrouve ensuite avec lb://ms-proprietaire.
"""
import atexit  # lance un code quand le programme s'arrête
import logging  # écrit des messages dans la console
import os  # lit les variables d'environnement

import py_eureka_client.eureka_client as eureka_client  # la bibliothèque qui parle à Eureka
from django.conf import settings  # les réglages de settings.py

log = logging.getLogger(__name__)  # l'outil qui écrit dans la console


def enregistrer():  # s'inscrire dans Eureka
    port = settings.SERVER_PORT  # 8081
    nom = settings.APPLICATION_NAME  # ms-proprietaire
    instance_ip = os.environ.get("EUREKA_INSTANCE_IP", "")  # son adresse IP, si on la donne
    instance_host = os.environ.get("EUREKA_INSTANCE_HOSTNAME", "")  # son nom de machine, si on le donne
    # un numéro unique : nom + port
    instance_id = f"{instance_host or nom}:{port}"
    # ------------------------------------------------------------
    # L'HISTOIRE : quelle adresse écrire dans l'annuaire ?
    #   Cas 1 : dans Docker (DB_HOST existe) -> l'adresse de la boîte, trouvée toute seule
    #   Cas 2 : sur le PC (pas de DB_HOST)   -> localhost, car le PC a plusieurs cartes réseau
    #           et on pourrait inscrire la mauvaise (la Gateway répondrait 503)
    # ------------------------------------------------------------
    if not os.environ.get("DB_HOST") and not instance_host and not instance_ip:  # SI on est sur le PC...
        instance_host = "localhost"  # ...ALORS on écrit localhost
        instance_ip = "127.0.0.1"  # la même adresse, en chiffres
    try:  # on essaie
        eureka_client.init(  # commence l'inscription
            eureka_server=settings.EUREKA_URL,  # OÙ est l'annuaire ?
            app_name=nom,  # MON nom
            vip_adr=nom,  # le nom utilisé par lb://ms-proprietaire
            instance_id=instance_id,  # mon numéro unique
            instance_host=instance_host,  # ma machine
            instance_ip=instance_ip,  # mon adresse IP
            instance_port=port,  # mon port
            # SI Eureka a un problème, on le note
            on_error=lambda err_type, err: log.warning("Eureka (%s) : %s", err_type, err),
        )
        atexit.register(eureka_client.stop)  # à l'arrêt : efface mon nom de l'annuaire
        # on le note dans la console
        log.warning("Enregistre dans Eureka (%s) sous le nom %s, port %s", settings.EUREKA_URL, nom, port)
    except Exception as exc:  # SI ça ne marche pas...
        # ...on le note et le service continue
        log.warning("Eureka indisponible, le service continue sans enregistrement : %s", exc)
