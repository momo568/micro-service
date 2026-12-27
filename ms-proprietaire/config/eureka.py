"""Enregistrement de ms-proprietaire (Django) dans Eureka, comme un client Spring.

La Gateway le retrouve ensuite avec lb://ms-proprietaire.
"""
import atexit
import logging
import os

import py_eureka_client.eureka_client as eureka_client
from django.conf import settings

log = logging.getLogger(__name__)


def enregistrer():
    port = settings.SERVER_PORT
    nom = settings.APPLICATION_NAME
    instance_ip = os.environ.get("EUREKA_INSTANCE_IP", "")
    instance_host = os.environ.get("EUREKA_INSTANCE_HOSTNAME", "")
    instance_id = f"{instance_host or nom}:{port}"
    # Hors Docker (pas de DB_HOST) : localhost, car le PC a plusieurs cartes reseau
    if not os.environ.get("DB_HOST") and not instance_host and not instance_ip:
        instance_host = "localhost"
        instance_ip = "127.0.0.1"
    try:
        eureka_client.init(
            eureka_server=settings.EUREKA_URL,
            app_name=nom,
            vip_adr=nom,
            instance_id=instance_id,
            instance_host=instance_host,
            instance_ip=instance_ip,
            instance_port=port,
            on_error=lambda err_type, err: log.warning("Eureka (%s) : %s", err_type, err),
        )
        atexit.register(eureka_client.stop)
        log.warning("Enregistre dans Eureka (%s) sous le nom %s, port %s", settings.EUREKA_URL, nom, port)
    except Exception as exc:
        log.warning("Eureka indisponible, le service continue sans enregistrement : %s", exc)
