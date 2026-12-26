# ------------------------------------------------------------
# RÔLE  : répondre aux demandes. C'est le cœur du service de Mahmoud.
# IMAGE : le Controller ET le Service d'Oumaima, dans un seul fichier.
# HISTOIRE : Sami arrive à la clinique.
#   1. il crée son compte      -> ProprietairesView.post
#   2. il se connecte          -> ConnexionView.post (il reçoit son badge)
#   3. il regarde sa fiche     -> ProprietaireDetailView.get
#   4. il change son téléphone -> ProprietaireDetailView.put
# ------------------------------------------------------------
"""API de ms-proprietaire.

La Gateway a deja verifie le JWT ; elle transmet l'appelant dans les en-tetes
X-User-Id et X-User-Role. Les appels internes (Feign depuis ms-rendezvous) n'ont pas ces en-tetes.
"""
from django.contrib.auth.hashers import check_password, make_password  # hacher et vérifier un mot de passe
from django.db import IntegrityError, connection, transaction  # erreurs et outils de la base
from django.http import HttpResponse, JsonResponse  # réponses simples
from django.shortcuts import get_object_or_404  # trouve une fiche, sinon 404
from prometheus_client import CONTENT_TYPE_LATEST, generate_latest  # les compteurs pour Prometheus
from rest_framework import status  # les codes HTTP : 201, 403...
from rest_framework.response import Response  # une réponse de l'API
from rest_framework.views import APIView  # une classe qui répond à GET, POST, PUT, DELETE

from .erreurs import reponse_erreur  # fabrique une erreur claire
from .jwt_utils import generer_jeton  # fabrique le badge
from .models import CompteStaff, Proprietaire, Role  # nos tables
# nos DTO (serializers)
from .serializers import (CompteStaffSerializer, ConnexionSerializer, CreationCompteSerializer,
                          # la suite
                          InscriptionSerializer, ModificationSerializer, ProprietaireSerializer)
from django.conf import settings  # les réglages

# la même phrase pour toutes les connexions refusées
MESSAGE_CONNEXION_REFUSEE = "Email ou mot de passe incorrect, ou compte desactive"


# ------------------------------------------------------------
# L'HISTOIRE : un email = une seule personne dans toute la clinique.
#   On regarde chez les clients ET chez le personnel.
# ------------------------------------------------------------
def _email_deja_utilise(email):  # cet email existe déjà ? oui / non
    """Un email est unique pour TOUS les comptes (proprietaires et personnel), car la connexion est commune."""
    # dans les clients OU dans le personnel
    return Proprietaire.objects.filter(email=email).exists() or CompteStaff.objects.filter(email=email).exists()


def _conflit_email():  # la réponse "email déjà pris"
    # 409
    return reponse_erreur(status.HTTP_409_CONFLICT, "Un compte existe deja avec cet email")


def _role(request):  # quel est le rôle de cette personne ?
    return request.headers.get("X-User-Role")  # lu sur l'étiquette collée par la Gateway


# ------------------------------------------------------------
# L'HISTOIRE : Sami est le client numéro 3.
#   Cas 1 : il ouvre la fiche 3 -> False, c'est la sienne, il peut
#   Cas 2 : il ouvre la fiche 5 -> True, c'est celle d'un autre, 403
# ------------------------------------------------------------
def _proprietaire_autre_compte(request, pk):  # essaie-t-il de voir la fiche d'un AUTRE ?
    """Un proprietaire ne peut lire ou modifier que sa propre fiche."""
    # c'est un client ET ce n'est pas son numéro
    return _role(request) == Role.PROPRIETAIRE and request.headers.get("X-User-Id") != str(pk)


class ProprietairesView(APIView):  # les clients
    """POST /api/proprietaires (inscription, publique)  |  GET /api/proprietaires?email="""

    # ------------------------------------------------------------
    # L'HISTOIRE : Sami crée son compte.
    #   Cas 1 : son email est mal écrit   -> 400
    #   Cas 2 : son email existe déjà     -> 409
    #   Cas 3 : tout est bon              -> 201, compte créé
    # ------------------------------------------------------------
    def post(self, request):  # POST = s'inscrire
        donnees = InscriptionSerializer(data=request.data)  # on lit les données envoyées
        donnees.is_valid(raise_exception=True)  # 400 si un champ est invalide
        v = donnees.validated_data  # les données vérifiées
        email = v["email"].lower()  # l'email en minuscules : SAMI@ = sami@
        if _email_deja_utilise(email):  # SI cet email est déjà pris...
            return _conflit_email()  # ...ALORS 409
        try:  # on essaie d'enregistrer
            with transaction.atomic():  # tout ou rien (comme @Transactional)
                proprietaire = Proprietaire.objects.create(  # crée la ligne dans la table
                    # on remplit les champs
                    nom=v["nom"], prenom=v["prenom"], email=email, telephone=v["telephone"],
                    adresse=v.get("adresse", ""),  # l'adresse, ou vide
                    # son choix, ou EMAIL par défaut
                    preference_notification=v.get("preference_notification") or settings.NOTIFICATION_PAR_DEFAUT,
                    mot_de_passe=make_password(v["mot_de_passe"]),  # HACHE le mot de passe : on ne garde jamais le vrai
                )
        except IntegrityError:  # deux inscriptions au meme moment : la contrainte unique de la base decide
            return _conflit_email()  # 409 aussi
        # la fiche créée, code 201
        reponse = Response(ProprietaireSerializer(proprietaire).data, status=status.HTTP_201_CREATED)
        reponse["Location"] = f"/api/proprietaires/{proprietaire.id}"  # l'adresse de la nouvelle fiche
        return reponse  # on répond

    # ------------------------------------------------------------
    # L'HISTOIRE : Ines cherche un client.
    #   Cas 1 : c'est Sami qui demande la liste -> 403
    #   Cas 2 : Ines, sans email                -> tous les clients
    #   Cas 3 : Ines, avec ?email=...           -> seulement ce client
    # ------------------------------------------------------------
    def get(self, request):  # GET = chercher
        if _role(request) == Role.PROPRIETAIRE:  # SI c'est un client...
            # ...ALORS 403 : réservé au personnel
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Recherche reservee au personnel de la clinique")
        requete = Proprietaire.objects.all()  # tous les clients
        email = request.query_params.get("email")  # l'email écrit après "?email="
        if email:  # SI un email est donné...
            requete = requete.filter(email=email.lower())  # ...ALORS on garde seulement celui-là
        return Response(ProprietaireSerializer(requete, many=True).data)  # on répond avec la liste


class ProprietaireDetailView(APIView):  # UN client
    """GET / PUT / DELETE /api/proprietaires/{id}"""

    def get(self, request, pk):  # GET = voir une fiche
        if _proprietaire_autre_compte(request, pk):  # SI c'est la fiche d'un autre client...
            # ...ALORS 403
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        # trouve la fiche (sinon 404) et la montre
        return Response(ProprietaireSerializer(get_object_or_404(Proprietaire, pk=pk)).data)

    def put(self, request, pk):  # PUT = modifier une fiche
        if _proprietaire_autre_compte(request, pk):  # SI c'est la fiche d'un autre client...
            # ...ALORS 403
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        proprietaire = get_object_or_404(Proprietaire, pk=pk)  # trouve la fiche (sinon 404)
        donnees = ModificationSerializer(data=request.data)  # on lit les changements
        donnees.is_valid(raise_exception=True)  # 400 si un champ est faux
        for champ, valeur in donnees.validated_data.items():  # pour chaque champ envoyé
            setattr(proprietaire, champ, valeur)  # on change ce champ (comme setTelephone(...))
        proprietaire.save()  # enregistre
        return Response(ProprietaireSerializer(proprietaire).data)  # montre la fiche modifiée

    # ------------------------------------------------------------
    # L'HISTOIRE : fermer un compte. On n'efface pas, on désactive (actif = False).
    #   Cas 1 : Sami ferme SON compte   -> oui
    #   Cas 2 : l'admin                 -> oui
    #   Cas 3 : un docteur ou Ines      -> non, 403
    # ------------------------------------------------------------
    def delete(self, request, pk):  # DELETE = désactiver
        """Desactivation logique : la fiche est conservee (historique, rendez-vous)."""
        if _proprietaire_autre_compte(request, pk):  # SI c'est le compte d'un autre client...
            # ...ALORS 403
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Acces refuse a la fiche d'un autre proprietaire")
        if _role(request) in (Role.VETERINAIRE, Role.SECRETAIRE):  # SI c'est un docteur ou une secrétaire...
            # ...ALORS 403
            return reponse_erreur(status.HTTP_403_FORBIDDEN, "Desactivation reservee au proprietaire ou a l'administrateur")
        proprietaire = get_object_or_404(Proprietaire, pk=pk)  # trouve la fiche (sinon 404)
        proprietaire.actif = False  # on désactive, on n'efface pas
        proprietaire.save(update_fields=["actif"])  # enregistre seulement ce champ
        # on répond
        return Response({"id": proprietaire.id, "actif": False, "message": "Compte proprietaire desactive"})


class ConnexionView(APIView):  # la connexion
    """POST /api/auth/login (publique) : renvoie un JWT signe."""

    # ------------------------------------------------------------
    # L'HISTOIRE : Sami tape son email et son mot de passe.
    #   1. on cherche l'email chez les clients, puis chez le personnel
    #   2. on compare le mot de passe avec la version hachée
    #   Cas 1 : email inconnu, mot de passe faux ou compte désactivé -> 401
    #   Cas 2 : tout est bon -> on lui donne un badge (JWT)
    # ------------------------------------------------------------
    def post(self, request):  # POST = se connecter
        donnees = ConnexionSerializer(data=request.data)  # on lit email et mot de passe
        donnees.is_valid(raise_exception=True)  # 400 s'il manque quelque chose
        email = donnees.validated_data["email"].lower()  # l'email en minuscules
        mot_de_passe = donnees.validated_data["mot_de_passe"]  # le mot de passe tapé

        compte = Proprietaire.objects.filter(email=email).first()  # on cherche chez les clients
        role = Role.PROPRIETAIRE  # si on trouve, c'est un client
        if compte is None:  # SI on n'a pas trouvé...
            compte = CompteStaff.objects.filter(email=email).first()  # ...ALORS on cherche chez le personnel
            role = compte.role if compte else None  # et on prend son rôle
        # Message generique : on ne dit pas si c'est l'email ou le mot de passe qui est faux
        # SI pas trouvé, OU désactivé, OU mauvais mot de passe...
        if compte is None or not compte.actif or not check_password(mot_de_passe, compte.mot_de_passe):
            # ...ALORS 401
            return reponse_erreur(status.HTTP_401_UNAUTHORIZED, MESSAGE_CONNEXION_REFUSEE)

        # fabrique le badge
        jeton, duree = generer_jeton(compte.id, compte.email, role, getattr(compte, "veterinaire_id", None))
        # on donne le badge, sa durée et le rôle
        return Response({"token": jeton, "type": "Bearer", "expiresIn": duree, "role": role, "id": compte.id})


class ComptesView(APIView):  # les comptes du personnel (admin seulement)
    """POST / GET /api/comptes : gestion des comptes du personnel (ADMIN, controle a la Gateway)."""

    # ------------------------------------------------------------
    # L'HISTOIRE : l'admin crée un compte pour Dr Amira.
    #   Il donne veterinaire_id = 1 : c'est le numéro de sa fiche chez Oumaima.
    #   Grâce à lui, Amira pourra changer SON planning.
    # ------------------------------------------------------------
    def post(self, request):  # POST = créer un compte
        donnees = CreationCompteSerializer(data=request.data)  # on lit les données
        donnees.is_valid(raise_exception=True)  # 400 si une donnée est fausse
        v = donnees.validated_data  # les données vérifiées
        email = v["email"].lower()  # l'email en minuscules
        if _email_deja_utilise(email):  # SI l'email est déjà pris...
            return _conflit_email()  # ...ALORS 409
        try:  # on essaie d'enregistrer
            with transaction.atomic():  # tout ou rien
                compte = CompteStaff.objects.create(  # crée la ligne dans la table
                    # on remplit les champs
                    email=email, nom=v["nom"], prenom=v["prenom"], role=v["role"],
                    # le lien avec la fiche, et le mot de passe haché
                    veterinaire_id=v.get("veterinaire_id"), mot_de_passe=make_password(v["mot_de_passe"]))
        except IntegrityError:  # SI la base dit "email déjà pris"...
            return _conflit_email()  # ...ALORS 409
        # le compte créé, code 201
        return Response(CompteStaffSerializer(compte).data, status=status.HTTP_201_CREATED)

    def get(self, request):  # GET = voir tous les comptes du personnel
        # la liste
        return Response(CompteStaffSerializer(CompteStaff.objects.all(), many=True).data)


class DesactivationCompteView(APIView):  # fermer un compte du personnel
    """PUT /api/comptes/{id}/desactivation"""

    def put(self, request, pk):  # PUT = désactiver
        compte = get_object_or_404(CompteStaff, pk=pk)  # trouve le compte (sinon 404)
        compte.actif = False  # on désactive
        compte.save(update_fields=["actif"])  # enregistre seulement ce champ
        return Response(CompteStaffSerializer(compte).data)  # montre le compte


# ------------------------------------------------------------
# L'HISTOIRE : l'infirmière de Docker demande "ça va ?"
#   Cas 1 : la base répond     -> UP
#   Cas 2 : elle ne répond pas -> DOWN, 503
# ------------------------------------------------------------
def sante(request):  # la page de santé
    """Equivalent de /actuator/health de Spring : utilise par Docker (healthcheck)."""
    try:  # on essaie
        with connection.cursor() as curseur:  # ouvre une connexion à la base
            curseur.execute("SELECT 1")  # une question toute simple à la base
        # elle répond : tout va bien
        return JsonResponse({"status": "UP", "components": {"db": {"status": "UP"}}})
    except Exception:  # SI elle ne répond pas...
        # ...ALORS malade, 503
        return JsonResponse({"status": "DOWN", "components": {"db": {"status": "DOWN"}}}, status=503)


def info(request):  # la carte de visite du service
    # son nom et sa technologie
    return JsonResponse({"app": {"name": "ms-proprietaire", "framework": "Django"}})


def metriques(request):  # les compteurs pour Prometheus
    """Equivalent de /actuator/prometheus de Spring : collecte par Prometheus."""
    # on donne tous les compteurs
    return HttpResponse(generate_latest(), content_type=CONTENT_TYPE_LATEST)
