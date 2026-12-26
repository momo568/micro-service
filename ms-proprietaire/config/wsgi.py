# ------------------------------------------------------------
# RÔLE  : le point de départ du service dans Docker (utilisé par gunicorn).
# ------------------------------------------------------------
import os  # lit les variables d'environnement

from django.core.wsgi import get_wsgi_application  # fabrique l'application Django

os.environ.setdefault("DJANGO_SETTINGS_MODULE", "config.settings")  # où sont les réglages ?
application = get_wsgi_application()  # l'application prête à répondre
