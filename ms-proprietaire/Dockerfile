# ------------------------------------------------------------
# L'HISTOIRE : on met le service de Mahmoud dans une boîte.
#   C'est du Python : pas besoin de Maven, ni de compiler.
# ------------------------------------------------------------
# ms-proprietaire : microservice Django
# Petite image avec Python 3.13
FROM python:3.13-slim
# Réglages : pas de fichiers .pyc, messages tout de suite, mode Docker
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    DJANGO_DEBUG=0
# Le dossier de travail dans la boîte
WORKDIR /app
# Les dependances d'abord : elles restent en cache si seul le code change
# Copie la liste des outils
COPY requirements.txt .
# Installe les outils (comme Maven avec pom.xml)
RUN pip install --no-cache-dir -r requirements.txt
# Copie le code
COPY . .
# Le port du service
EXPOSE 8081
# 1) cree/maj les tables de proprietaire_db  2) demarre le serveur (gunicorn)
# La commande de démarrage
CMD ["sh", "-c", "python manage.py migrate --noinput && gunicorn config.wsgi:application --bind 0.0.0.0:${SERVER_PORT:-8081} --workers 1 --threads 4 --access-logfile -"]
