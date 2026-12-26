# ------------------------------------------------------------
# RÔLE  : la liste des adresses et qui répond.
# IMAGE : le plan des bureaux. Chez Oumaima, c'est @GetMapping, @PostMapping...
# ASTUCE : ^ = début, $ = fin, /? = "/" facultatif, (?P<pk>\d+) = un numéro.
# ------------------------------------------------------------
from django.urls import path, re_path  # outils pour écrire les adresses

from . import views  # les fonctions qui répondent

urlpatterns = [  # la liste des adresses
    # s'inscrire, ou chercher un client
    re_path(r"^api/proprietaires/?$", views.ProprietairesView.as_view()),
    # voir, modifier, désactiver UN client
    re_path(r"^api/proprietaires/(?P<pk>\d+)/?$", views.ProprietaireDetailView.as_view()),
    re_path(r"^api/auth/login/?$", views.ConnexionView.as_view()),  # se connecter
    re_path(r"^api/comptes/?$", views.ComptesView.as_view()),  # créer ou voir les comptes du personnel
    # désactiver un compte du personnel
    re_path(r"^api/comptes/(?P<pk>\d+)/desactivation/?$", views.DesactivationCompteView.as_view()),
    path("actuator/health", views.sante),  # "ça va ?" (pour Docker)
    path("actuator/info", views.info),  # qui suis-je ?
    path("actuator/prometheus", views.metriques),  # les compteurs (pour Prometheus)
]
