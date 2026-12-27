from django.urls import include, path

urlpatterns = [
    path("", include("proprietaires.urls")),
]

handler404 = "proprietaires.erreurs.page_introuvable"
handler500 = "proprietaires.erreurs.erreur_serveur"
