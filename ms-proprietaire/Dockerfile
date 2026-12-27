# ms-proprietaire : microservice Django
FROM python:3.13-slim
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    DJANGO_DEBUG=0
WORKDIR /app
# Les dependances d'abord : elles restent en cache si seul le code change
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
EXPOSE 8081
# 1) cree/maj les tables de proprietaire_db  2) demarre le serveur (gunicorn)
CMD ["sh", "-c", "python manage.py migrate --noinput && gunicorn config.wsgi:application --bind 0.0.0.0:${SERVER_PORT:-8081} --workers 1 --threads 4 --access-logfile -"]
