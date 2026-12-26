# ------------------------------------------------------------
# RÔLE  : fabriquer le badge (JWT).
# IMAGE : la machine qui imprime les badges.
# HISTOIRE : Sami se connecte. On lui imprime un badge avec :
#   son numéro, son email, son rôle, et l'heure de fin (60 minutes).
#   Puis on SIGNE le badge avec la clé secrète.
#   Cas 1 : personne n'a touché au badge -> la signature est bonne
#   Cas 2 : Sami écrit "ADMIN" à la place -> la signature est fausse, 401
# ------------------------------------------------------------
"""Creation du jeton JWT (HS256). La Gateway verifie la signature avec la meme cle."""
from datetime import datetime, timedelta, timezone  # la date, l'heure, une durée

import jwt  # la bibliothèque qui fabrique les JWT
from django.conf import settings  # les réglages


def generer_jeton(identifiant, email, role, veterinaire_id=None):  # fabrique un badge
    maintenant = datetime.now(timezone.utc)  # l'heure de maintenant
    # maintenant + 60 minutes
    expiration = maintenant + timedelta(minutes=settings.JWT_EXPIRATION_MINUTES)
    contenu = {  # ce qui est écrit sur le badge
        "sub": str(identifiant),  # le numéro du compte
        "email": email,  # son email
        "role": role,  # son rôle : PROPRIETAIRE, VETERINAIRE...
        "iss": "ms-proprietaire",  # qui a fabriqué le badge
        "iat": maintenant,  # heure de création
        "exp": expiration,  # heure de fin
    }
    if veterinaire_id is not None:  # SI c'est un docteur...
        # Permet a ms-veterinaire de verifier qu'un veterinaire ne gere que son propre planning
        contenu["veterinaireId"] = veterinaire_id  # ...ALORS on ajoute le numéro de sa fiche
    # signe le badge, et renvoie aussi la durée en secondes (3600)
    return jwt.encode(contenu, settings.JWT_SECRET, algorithm="HS256"), settings.JWT_EXPIRATION_MINUTES * 60
