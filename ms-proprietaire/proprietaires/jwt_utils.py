"""Creation du jeton JWT (HS256). La Gateway verifie la signature avec la meme cle."""
from datetime import datetime, timedelta, timezone

import jwt
from django.conf import settings


def generer_jeton(identifiant, email, role, veterinaire_id=None):
    maintenant = datetime.now(timezone.utc)
    expiration = maintenant + timedelta(minutes=settings.JWT_EXPIRATION_MINUTES)
    contenu = {
        "sub": str(identifiant),
        "email": email,
        "role": role,
        "iss": "ms-proprietaire",
        "iat": maintenant,
        "exp": expiration,
    }
    if veterinaire_id is not None:
        # Permet a ms-veterinaire de verifier qu'un veterinaire ne gere que son propre planning
        contenu["veterinaireId"] = veterinaire_id
    return jwt.encode(contenu, settings.JWT_SECRET, algorithm="HS256"), settings.JWT_EXPIRATION_MINUTES * 60
