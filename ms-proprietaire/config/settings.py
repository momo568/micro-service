"""Parametres Django de ms-proprietaire."""
import logging
import os
from pathlib import Path

from config.cloud_config import charger_config

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s [ms-proprietaire] %(name)s : %(message)s")

BASE_DIR = Path(__file__).resolve().parent.parent
APPLICATION_NAME = "ms-proprietaire"
SERVER_PORT = int(os.environ.get("SERVER_PORT", "8081"))

# --- Configuration externalisee (Config Server) ---
CLOUD = charger_config(APPLICATION_NAME)

SECRET_KEY = os.environ.get("DJANGO_SECRET_KEY", "django-dev-key-ms-proprietaire-a-changer")
DEBUG = os.environ.get("DJANGO_DEBUG", "1") == "1"
ALLOWED_HOSTS = ["*"]  # le service n'est expose qu'a travers la Gateway

INSTALLED_APPS = [
    "django.contrib.contenttypes",
    "django.contrib.auth",
    "rest_framework",
    "proprietaires",
]

MIDDLEWARE = [
    "django.middleware.common.CommonMiddleware",
    "proprietaires.middleware.JournalAccesMiddleware",
]

ROOT_URLCONF = "config.urls"
WSGI_APPLICATION = "config.wsgi.application"
APPEND_SLASH = False

# --- Base de donnees propre au service : proprietaire_db ---
# MySQL dans Docker (DB_HOST defini), SQLite en local pour developper sans serveur
if os.environ.get("DB_HOST"):
    DATABASES = {
        "default": {
            "ENGINE": "django.db.backends.mysql",
            "NAME": os.environ.get("DB_NAME", "proprietaire_db"),
            "USER": os.environ.get("DB_USER", "medicarnet"),
            "PASSWORD": os.environ.get("DB_PASSWORD", ""),
            "HOST": os.environ["DB_HOST"],
            "PORT": os.environ.get("DB_PORT", "3306"),
            "OPTIONS": {"charset": "utf8mb4"},
        }
    }
else:
    DATABASES = {"default": {"ENGINE": "django.db.backends.sqlite3", "NAME": BASE_DIR / "proprietaire_db.sqlite3"}}

DEFAULT_AUTO_FIELD = "django.db.models.BigAutoField"
LANGUAGE_CODE = "fr-fr"
TIME_ZONE = "UTC"
USE_TZ = True

# --- JWT (cle partagee avec la Gateway, fournie par le Config Server) ---
JWT_SECRET = CLOUD.get("jwt.secret") or os.environ.get("JWT_SECRET", "")
JWT_EXPIRATION_MINUTES = int(CLOUD.get("jwt.expiration-minutes", "60"))
if not JWT_SECRET:
    logging.getLogger(__name__).warning("Aucune cle JWT (Config Server injoignable et JWT_SECRET absent)")

# --- Eureka ---
EUREKA_ENABLED = os.environ.get("EUREKA_ENABLED", "1") == "1"
EUREKA_URL = CLOUD.get("eureka.client.service-url.defaultZone") or os.environ.get("EUREKA_URL", "http://localhost:8761/eureka/")

NOTIFICATION_PAR_DEFAUT = CLOUD.get("medicarnet.proprietaire.notification-par-defaut", "EMAIL")

# --- Django REST framework : JSON uniquement, l'authentification est faite par la Gateway ---
REST_FRAMEWORK = {
    "DEFAULT_RENDERER_CLASSES": ["rest_framework.renderers.JSONRenderer"],
    "DEFAULT_PARSER_CLASSES": ["rest_framework.parsers.JSONParser"],
    "DEFAULT_AUTHENTICATION_CLASSES": [],
    "DEFAULT_PERMISSION_CLASSES": ["rest_framework.permissions.AllowAny"],
    "UNAUTHENTICATED_USER": None,
    "EXCEPTION_HANDLER": "proprietaires.erreurs.gestionnaire_exceptions",
}
