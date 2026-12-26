# ------------------------------------------------------------
# RÔLE  : transformer les erreurs en messages clairs.
# IMAGE : la même chose que GlobalExceptionHandler chez Oumaima.
#   Toujours : l'heure, le code, l'erreur, le message.
# ------------------------------------------------------------
"""Erreurs renvoyees en JSON clair : jamais de trace technique brute."""
from datetime import datetime, timezone  # la date et l'heure

from django.http import JsonResponse  # une réponse JSON simple
from rest_framework import status  # les codes HTTP : 400, 404...
from rest_framework.exceptions import ValidationError  # erreur : donnée fausse
from rest_framework.response import Response  # une réponse de l'API
from rest_framework.views import exception_handler  # le gestionnaire d'erreurs normal

# chaque code et son nom
RAISONS = {400: "Bad Request", 401: "Unauthorized", 403: "Forbidden", 404: "Not Found",
           # la suite
           405: "Method Not Allowed", 409: "Conflict", 500: "Internal Server Error", 503: "Service Unavailable"}


def corps_erreur(code, message, details=None):  # fabrique le contenu de l'erreur
    # l'heure et le code
    corps = {"timestamp": datetime.now(timezone.utc).isoformat(), "status": code,
             "error": RAISONS.get(code, ""), "message": message}  # le nom de l'erreur et le message
    if details:  # SI on a des détails...
        corps["details"] = details  # ...ALORS on les ajoute
    return corps  # on renvoie le contenu


def reponse_erreur(code, message, details=None):  # fabrique la réponse complète
    return Response(corps_erreur(code, message, details), status=code)  # contenu + code


# ------------------------------------------------------------
# L'HISTOIRE : une erreur arrive dans l'API.
#   Cas 1 : donnée fausse (email mal écrit) -> 400 "Donnees invalides" + détails
#   Cas 2 : fiche introuvable              -> 404 "Ressource introuvable"
#   Cas 3 : erreur inconnue                -> on laisse Django s'en occuper
# ------------------------------------------------------------
def gestionnaire_exceptions(exc, context):  # attrape toutes les erreurs de l'API
    reponse = exception_handler(exc, context)  # la réponse normale
    if reponse is None:  # SI l'erreur est inconnue...
        return reponse  # ...ALORS on laisse Django s'en occuper
    if isinstance(exc, ValidationError):  # SI une donnée est fausse...
        # ...ALORS 400 avec les détails
        return reponse_erreur(status.HTTP_400_BAD_REQUEST, "Donnees invalides", reponse.data)
    # sinon on lit le message
    message = reponse.data.get("detail", "Erreur") if isinstance(reponse.data, dict) else str(reponse.data)
    if reponse.status_code == 404:  # SI c'est introuvable...
        message = "Ressource introuvable"  # ...ALORS une phrase claire
    return reponse_erreur(reponse.status_code, str(message))  # on renvoie le code et le message


def page_introuvable(request, exception=None):  # quand l'adresse n'existe pas
    # 404
    return JsonResponse(corps_erreur(404, f"Chemin introuvable : {request.path}"), status=404)


def erreur_serveur(request):  # quand le serveur a un problème
    # 500, sans montrer le détail technique
    return JsonResponse(corps_erreur(500, "Erreur interne du service ms-proprietaire"), status=500)
