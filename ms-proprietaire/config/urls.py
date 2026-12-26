# ------------------------------------------------------------
# RÔLE  : le point de départ des adresses.
# ------------------------------------------------------------
from django.urls import include, path  # outils pour écrire les adresses

urlpatterns = [  # la liste des adresses
    path("", include("proprietaires.urls")),  # toutes les adresses sont dans proprietaires/urls.py
]

handler404 = "proprietaires.erreurs.page_introuvable"  # adresse inconnue : cette fonction répond
handler500 = "proprietaires.erreurs.erreur_serveur"  # erreur du serveur : cette fonction répond
