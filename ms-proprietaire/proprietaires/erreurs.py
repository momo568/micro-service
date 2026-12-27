"""Erreurs renvoyees en JSON clair : jamais de trace technique brute."""
from datetime import datetime, timezone

from django.http import JsonResponse
from rest_framework import status
from rest_framework.exceptions import ValidationError
from rest_framework.response import Response
from rest_framework.views import exception_handler

RAISONS = {400: "Bad Request", 401: "Unauthorized", 403: "Forbidden", 404: "Not Found",
           405: "Method Not Allowed", 409: "Conflict", 500: "Internal Server Error", 503: "Service Unavailable"}


def corps_erreur(code, message, details=None):
    corps = {"timestamp": datetime.now(timezone.utc).isoformat(), "status": code,
             "error": RAISONS.get(code, ""), "message": message}
    if details:
        corps["details"] = details
    return corps


def reponse_erreur(code, message, details=None):
    return Response(corps_erreur(code, message, details), status=code)


def gestionnaire_exceptions(exc, context):
    reponse = exception_handler(exc, context)
    if reponse is None:
        return reponse
    if isinstance(exc, ValidationError):
        return reponse_erreur(status.HTTP_400_BAD_REQUEST, "Donnees invalides", reponse.data)
    message = reponse.data.get("detail", "Erreur") if isinstance(reponse.data, dict) else str(reponse.data)
    if reponse.status_code == 404:
        message = "Ressource introuvable"
    return reponse_erreur(reponse.status_code, str(message))


def page_introuvable(request, exception=None):
    return JsonResponse(corps_erreur(404, f"Chemin introuvable : {request.path}"), status=404)


def erreur_serveur(request):
    return JsonResponse(corps_erreur(500, "Erreur interne du service ms-proprietaire"), status=500)
