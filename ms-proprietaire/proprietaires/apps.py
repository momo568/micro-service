import os
import sys

from django.apps import AppConfig
from django.conf import settings


class ProprietairesConfig(AppConfig):
    default_auto_field = "django.db.models.BigAutoField"
    name = "proprietaires"

    def ready(self):
        # Pas d'enregistrement Eureka pour les commandes d'administration (migrate, test...)
        commandes_sans_eureka = {"migrate", "makemigrations", "test", "shell", "check", "showmigrations", "createsuperuser"}
        if not settings.EUREKA_ENABLED or commandes_sans_eureka.intersection(sys.argv):
            return
        # Avec "runserver" (rechargement auto), Django lance 2 processus : on s'enregistre seulement dans celui qui sert
        rechargement_auto = "runserver" in sys.argv and "--noreload" not in sys.argv
        if rechargement_auto and os.environ.get("RUN_MAIN") != "true":
            return
        from config.eureka import enregistrer
        enregistrer()
