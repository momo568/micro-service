# ------------------------------------------------------------
# RÔLE  : tous les réglages du service Django.
# IMAGE : l'application.properties d'Oumaima, mais en Python.
# ASTUCE : os.environ.get("NOM", "valeur") = SI la variable existe (Docker), on la prend, SINON la valeur.
# ------------------------------------------------------------
"""Parametres Django de ms-proprietaire."""
import logging  # écrit des messages dans la console
import os  # lit les variables d'environnement
from pathlib import Path  # gère les chemins de fichiers

from config.cloud_config import charger_config  # notre fonction qui demande au Config Server

# le format des messages : heure, niveau, texte
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s [ms-proprietaire] %(name)s : %(message)s")

BASE_DIR = Path(__file__).resolve().parent.parent  # le dossier du projet
APPLICATION_NAME = "ms-proprietaire"  # le nom du service (comme spring.application.name)
SERVER_PORT = int(os.environ.get("SERVER_PORT", "8081"))  # le port : 8081 (comme server.port)

# --- Configuration externalisee (Config Server) ---
CLOUD = charger_config(APPLICATION_NAME)  # les réglages reçus du Config Server

# clé interne de Django (pas la clé JWT)
SECRET_KEY = os.environ.get("DJANGO_SECRET_KEY", "django-dev-key-ms-proprietaire-a-changer")
DEBUG = os.environ.get("DJANGO_DEBUG", "1") == "1"  # 1 = mode développement, 0 = mode Docker
ALLOWED_HOSTS = ["*"]  # le service n'est expose qu'a travers la Gateway

INSTALLED_APPS = [  # les parties de Django utilisées
    "django.contrib.contenttypes",  # outil interne de Django
    "django.contrib.auth",  # donne le hachage des mots de passe
    "rest_framework",  # pour créer une API REST
    "proprietaires",  # notre application
]

MIDDLEWARE = [  # les étapes traversées par chaque demande
    "django.middleware.common.CommonMiddleware",  # étape normale de Django
    "proprietaires.middleware.JournalAccesMiddleware",  # notre carnet de visites
]

ROOT_URLCONF = "config.urls"  # où sont les adresses (URL)
WSGI_APPLICATION = "config.wsgi.application"  # le point de départ en Docker
APPEND_SLASH = False  # ne pas ajouter "/" à la fin des adresses

# --- Base de donnees propre au service : proprietaire_db ---
# MySQL dans Docker (DB_HOST defini), SQLite en local pour developper sans serveur
# ------------------------------------------------------------
# L'HISTOIRE : quelle base de données utiliser ?
#   Cas 1 : DB_HOST existe (Docker) -> MySQL
#   Cas 2 : DB_HOST n'existe pas (PC) -> SQLite, un simple fichier
# ------------------------------------------------------------
if os.environ.get("DB_HOST"):  # SI on est dans Docker...
    DATABASES = {  # ...ALORS MySQL
        "default": {  # la base principale
            "ENGINE": "django.db.backends.mysql",  # le type : MySQL
            "NAME": os.environ.get("DB_NAME", "proprietaire_db"),  # le nom de la base
            "USER": os.environ.get("DB_USER", "medicarnet"),  # l'utilisateur
            "PASSWORD": os.environ.get("DB_PASSWORD", ""),  # le mot de passe
            "HOST": os.environ["DB_HOST"],  # la boîte mysql-proprietaire
            "PORT": os.environ.get("DB_PORT", "3306"),  # le port de MySQL
            "OPTIONS": {"charset": "utf8mb4"},  # accepte toutes les lettres et les accents
        }
    }
else:  # SINON (sur le PC)...
    # ...un fichier SQLite
    DATABASES = {"default": {"ENGINE": "django.db.backends.sqlite3", "NAME": BASE_DIR / "proprietaire_db.sqlite3"}}

DEFAULT_AUTO_FIELD = "django.db.models.BigAutoField"  # les id sont de grands nombres : 1, 2, 3...
LANGUAGE_CODE = "fr-fr"  # messages en français
TIME_ZONE = "UTC"  # l'heure universelle
USE_TZ = True  # garde le fuseau horaire avec la date

# --- JWT (cle partagee avec la Gateway, fournie par le Config Server) ---
JWT_SECRET = CLOUD.get("jwt.secret") or os.environ.get("JWT_SECRET", "")  # la clé des badges (la MÊME que la Gateway)
JWT_EXPIRATION_MINUTES = int(CLOUD.get("jwt.expiration-minutes", "60"))  # durée du badge : 60 minutes
if not JWT_SECRET:  # SI il n'y a pas de clé...
    # ...on le signale dans la console
    logging.getLogger(__name__).warning("Aucune cle JWT (Config Server injoignable et JWT_SECRET absent)")

# --- Eureka ---
EUREKA_ENABLED = os.environ.get("EUREKA_ENABLED", "1") == "1"  # 1 = on s'inscrit dans Eureka
# l'adresse de l'annuaire
EUREKA_URL = CLOUD.get("eureka.client.service-url.defaultZone") or os.environ.get("EUREKA_URL", "http://localhost:8761/eureka/")

# EMAIL, lu dans ms-proprietaire.properties
NOTIFICATION_PAR_DEFAUT = CLOUD.get("medicarnet.proprietaire.notification-par-defaut", "EMAIL")

# --- Django REST framework : JSON uniquement, l'authentification est faite par la Gateway ---
REST_FRAMEWORK = {  # réglages de l'API REST
    # on répond en JSON
    "DEFAULT_RENDERER_CLASSES": ["rest_framework.renderers.JSONRenderer"],
    "DEFAULT_PARSER_CLASSES": ["rest_framework.parsers.JSONParser"],  # on lit du JSON
    "DEFAULT_AUTHENTICATION_CLASSES": [],  # pas de vérification ici : la Gateway l'a déjà faite
    # Django laisse passer (les règles sont dans views.py)
    "DEFAULT_PERMISSION_CLASSES": ["rest_framework.permissions.AllowAny"],
    "UNAUTHENTICATED_USER": None,  # pas d'utilisateur Django
    # qui gère les erreurs ? notre fonction dans erreurs.py
    "EXCEPTION_HANDLER": "proprietaires.erreurs.gestionnaire_exceptions",
}
