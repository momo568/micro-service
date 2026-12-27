"""API de ms-proprietaire.

La Gateway a deja verifie le JWT ; elle transmet l'appelant dans les en-tetes
X-User-Id et X-User-Role. Les appels internes (Feign depuis ms-rendezvous) n'ont pas ces en-tetes.
"""
from django.contrib.auth.hashers import check_password, make_password
from django.db import IntegrityError, connection, transaction
from django.http import HttpResponse, JsonResponse
from django.shortcuts import get_object_or_404
from prometheus_client import CONTENT_TYPE_LATEST, generate_latest
from rest_framework import status
from rest_framework.response import Response
from rest_framework.views import APIView

from .erreurs import reponse_erreur
from .jwt_utils import generer_jeton
from .models import CompteStaff, Proprietaire, Role
from .serializers import (CompteStaffSerializer, ConnexionSerializer, CreationCompteSerializer,
                          InscriptionSerializer, ModificationSerializer, ProprietaireSerializer)
from django.conf import settings

MESSAGE_CONNEXION_REFUSEE = "Email ou mot de passe incorrect, ou compte desactive"


def _email_deja_utilise(email):
    """Un email est unique pour TOUS les comptes (proprietaires et personnel), car la connexion est commune."""
    return Proprietaire.objects.filter(email=email).exists() or CompteStaff.objects.filter(email=email).exists()


def _conflit_email():
    return reponse_erreur(status.HTTP_409_CONFLICT, "Un compte existe deja avec cet email")


def _role(request):
    return request.headers.get("X-User-Role")


def _proprietaire_autre_compte(request, pk):
    """Un proprietaire ne peut lire ou modifier que sa propre fiche."""
    return _role(request) == Role.PROPRIETAIRE and request.headers.get("X-User-Id") != str(pk)


class ProprietairesView(APIView):
    """POST /api/proprietaires (inscription, publique)  |  GET /api/proprietaires?email="""

    def post(self, request):
        donnees = InscriptionSerializer(data=request.data)
        donnees.is_valid(raise_exception=True)  # 400 si un champ est invalide
        v = donnees.validated_data
        email = v["email"].lower()
        if _email_deja_utilise(email):
            return _conflit_email()
        try:
            with transaction.atomic():
                proprietaire = Proprietaire.objects.create(
                    nom=v["nom"], prenom=v["prenom"], email=email, telephone=v["telephone"],
                    adresse=v.get("adresse", ""),
                    preference_notification=v.get("preference_notification") or settings.NOTIFICATION_PAR_DEFAUT,
                    mot_de_passe=make_password(v["mot_de_passe"]),
                )
        except IntegrityError:  # deux inscriptions au meme moment : la contrainte unique de la base decide
            return _conflit_email()
        reponse = Response(ProprietaireSerializer(proprietaire).data, status=status.HTTP_201_CREATED)
        reponse["Location"] = f"/api/proprietaires/{proprietaire.id}"
        return reponse

    def get(self, request):
        if _role(request) == Role.PROPRIETAIRE:
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Recherche reservee au personnel de la clinique")
        requete = Proprietaire.objects.all()
        email = request.query_params.get("email")
        if email:
            requete = requete.filter(email=email.lower())
        return Response(ProprietaireSerializer(requete, many=True).data)


class ProprietaireDetailView(APIView):
    """GET / PUT / DELETE /api/proprietaires/{id}"""

    def get(self, request, pk):
        if _proprietaire_autre_compte(request, pk):
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        return Response(ProprietaireSerializer(get_object_or_404(Proprietaire, pk=pk)).data)

    def put(self, request, pk):
        if _proprietaire_autre_compte(request, pk):
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        proprietaire = get_object_or_404(Proprietaire, pk=pk)
        donnees = ModificationSerializer(data=request.data)
        donnees.is_valid(raise_exception=True)
        for champ, valeur in donnees.validated_data.items():
            setattr(proprietaire, champ, valeur)
        proprietaire.save()
        return Response(ProprietaireSerializer(proprietaire).data)

    def delete(self, request, pk):
        """Desactivation logique : la fiche est conservee (historique, rendez-vous)."""
        if _proprietaire_autre_compte(request, pk):
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        if _role(request) in (Role.VETERINAIRE, Role.SECRETAIRE):
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Desactivation reservee au proprietaire ou a l'administrateur")
        proprietaire = get_object_or_404(Proprietaire, pk=pk)
        proprietaire.actif = False
        proprietaire.save(update_fields=["actif"])
        return Response({"id": proprietaire.id, "actif": False, "message": "Compte proprietaire desactive"})


class ConnexionView(APIView):
    """POST /api/auth/login (publique) : renvoie un JWT signe."""

    def post(self, request):
        donnees = ConnexionSerializer(data=request.data)
        donnees.is_valid(raise_exception=True)
        email = donnees.validated_data["email"].lower()
        mot_de_passe = donnees.validated_data["mot_de_passe"]

        compte = Proprietaire.objects.filter(email=email).first()
        role = Role.PROPRIETAIRE
        if compte is None:
            compte = CompteStaff.objects.filter(email=email).first()
            role = compte.role if compte else None
        # Message generique : on ne dit pas si c'est l'email ou le mot de passe qui est faux
        if compte is None or not compte.actif or not check_password(mot_de_passe, compte.mot_de_passe):
            return reponse_erreur(status.HTTP_401_UNAUTHORIZED, MESSAGE_CONNEXION_REFUSEE)

        jeton, duree = generer_jeton(compte.id, compte.email, role, getattr(compte, "veterinaire_id", None))
        return Response({"token": jeton, "type": "Bearer", "expiresIn": duree, "role": role, "id": compte.id})


class ComptesView(APIView):
    """POST / GET /api/comptes : gestion des comptes du personnel (ADMIN, controle a la Gateway)."""

    def post(self, request):
        donnees = CreationCompteSerializer(data=request.data)
        donnees.is_valid(raise_exception=True)
        v = donnees.validated_data
        email = v["email"].lower()
        if _email_deja_utilise(email):
            return _conflit_email()
        try:
            with transaction.atomic():
                compte = CompteStaff.objects.create(
                    email=email, nom=v["nom"], prenom=v["prenom"], role=v["role"],
                    veterinaire_id=v.get("veterinaire_id"), mot_de_passe=make_password(v["mot_de_passe"]))
        except IntegrityError:
            return _conflit_email()
        return Response(CompteStaffSerializer(compte).data, status=status.HTTP_201_CREATED)

    def get(self, request):
        return Response(CompteStaffSerializer(CompteStaff.objects.all(), many=True).data)


class DesactivationCompteView(APIView):
    """PUT /api/comptes/{id}/desactivation"""

    def put(self, request, pk):
        compte = get_object_or_404(CompteStaff, pk=pk)
        compte.actif = False
        compte.save(update_fields=["actif"])
        return Response(CompteStaffSerializer(compte).data)


def sante(request):
    """Equivalent de /actuator/health de Spring : utilise par Docker (healthcheck)."""
    try:
        with connection.cursor() as curseur:
            curseur.execute("SELECT 1")
        return JsonResponse({"status": "UP", "components": {"db": {"status": "UP"}}})
    except Exception:
        return JsonResponse({"status": "DOWN", "components": {"db": {"status": "DOWN"}}}, status=503)


def info(request):
    return JsonResponse({"app": {"name": "ms-proprietaire", "framework": "Django"}})


def metriques(request):
    """Equivalent de /actuator/prometheus de Spring : collecte par Prometheus."""
    return HttpResponse(generate_latest(), content_type=CONTENT_TYPE_LATEST)
