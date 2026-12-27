from django.urls import path, re_path

from . import views

urlpatterns = [
    re_path(r"^api/proprietaires/?$", views.ProprietairesView.as_view()),
    re_path(r"^api/proprietaires/(?P<pk>\d+)/?$", views.ProprietaireDetailView.as_view()),
    re_path(r"^api/auth/login/?$", views.ConnexionView.as_view()),
    re_path(r"^api/comptes/?$", views.ComptesView.as_view()),
    re_path(r"^api/comptes/(?P<pk>\d+)/desactivation/?$", views.DesactivationCompteView.as_view()),
    path("actuator/health", views.sante),
    path("actuator/info", views.info),
    path("actuator/prometheus", views.metriques),
]
