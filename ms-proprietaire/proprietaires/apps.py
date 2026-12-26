# ------------------------------------------------------------
# RÔLE  : le code lancé quand le service démarre.
# HISTOIRE : Mahmoud arrive au travail et s'inscrit dans l'annuaire.
#   Cas 1 : il démarre vraiment le service -> il s'inscrit dans Eureka|  Cas 2 : il lance juste "migrate" ou "test" -> il ne s'inscrit pas
# ------------------------------------------------------------
import os  # lit les variables d'environnement
import sys  # lit la commande tapée

from django.apps import AppConfig  # la carte d'identité d'une application Django
from django.conf import settings  # les réglages


class ProprietairesConfig(AppConfig):  # la carte d'identité de notre application
    default_auto_field = "django.db.models.BigAutoField"  # les id sont de grands nombres
    name = "proprietaires"  # son nom

    def ready(self):  # lancée une fois, au démarrage
        # Pas d'enregistrement Eureka pour les commandes d'administration (migrate, test...)
        # les commandes qui ne démarrent pas le service
        commandes_sans_eureka = {"migrate", "makemigrations", "test", "shell", "check", "showmigrations", "createsuperuser"}
        # SI Eureka est désactivé OU c'est une de ces commandes...
        if not settings.EUREKA_ENABLED or commandes_sans_eureka.intersection(sys.argv):
            return  # ...ALORS on s'arrête ici
        # Avec "runserver" (rechargement auto), Django lance 2 processus : on s'enregistre seulement dans celui qui sert
        # sur le PC, Django relance le service tout seul
        rechargement_auto = "runserver" in sys.argv and "--noreload" not in sys.argv
        if rechargement_auto and os.environ.get("RUN_MAIN") != "true":  # SI c'est le premier des 2 processus...
            return  # ...ALORS on s'arrête, pour ne pas s'inscrire 2 fois
        from config.eureka import enregistrer  # on prend la fonction d'inscription
        enregistrer()  # et on s'inscrit
