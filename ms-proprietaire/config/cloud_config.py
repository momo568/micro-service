# ------------------------------------------------------------
# RÔLE  : demander les réglages au Config Server d'Oumaima.
# IMAGE : le client qui va à la pharmacie.
# HISTOIRE : ms-proprietaire démarre et a besoin de ses réglages.
#   Cas 1 : le Config Server répond  -> il reçoit la clé JWT, l'adresse d'Eureka...
#   Cas 2 : il ne répond pas         -> il essaie 5 fois, puis continue sans
# POURQUOI ce fichier ? Spring le fait tout seul avec une ligne. Django non : il faut l'écrire.
# ------------------------------------------------------------
"""Client du Spring Cloud Config Server pour Django.

Equivalent Python de `spring.config.import=optional:configserver:http://...` :
au demarrage, on lit GET {CONFIG_SERVER_URL}/{application}/{profil}
et on fusionne les fichiers renvoyes (le plus specifique gagne).
"""
import logging  # écrit des messages dans la console
import os  # lit les variables d'environnement (Docker)
import re  # cherche une forme dans un texte
import time  # permet d'attendre

import requests  # envoie des demandes HTTP

log = logging.getLogger(__name__)  # l'outil qui écrit dans la console
_PLACEHOLDER = re.compile(r"\$\{([^}:]+)(?::([^}]*))?\}")  # la forme à chercher : ${NOM:valeur}


# ------------------------------------------------------------
# L'HISTOIRE : dans les fichiers, on trouve ${EUREKA_URL:http://localhost:8761}.
#   Cas 1 : EUREKA_URL existe (Docker) -> on prend sa valeur
#   Cas 2 : un autre réglage a ce nom  -> on prend ce réglage
#   Cas 3 : rien n'existe              -> on prend ce qui est après les ":"
# ------------------------------------------------------------
def _resoudre(valeur, props):  # remplace ${...} par la vraie valeur
    """Remplace ${NOM:defaut} par la variable d'environnement NOM, une autre propriete, ou la valeur par defaut."""
    def remplacer(m):  # appelée pour chaque ${...} trouvé
        nom, defaut = m.group(1), m.group(2)  # le nom, et la valeur après ":"
        if nom in os.environ:  # SI la variable existe dans l'environnement...
            return os.environ[nom]  # ...ALORS on la prend
        if nom in props:  # SI un autre réglage a ce nom...
            return str(props[nom])  # ...ALORS on le prend
        return defaut if defaut is not None else m.group(0)  # SINON la valeur par défaut
    return _PLACEHOLDER.sub(remplacer, str(valeur))  # remplace tous les ${...} du texte


# ------------------------------------------------------------
# L'HISTOIRE : le client va à la pharmacie.
#   1. il demande : http://localhost:8888/ms-proprietaire/default
#   2. il reçoit plusieurs feuilles : la commune et la sienne
#   3. si les deux disent le contraire, c'est la SIENNE qui gagne
# ------------------------------------------------------------
def charger_config(application, profil="default", tentatives=5):  # 5 essais au maximum
    # l'adresse du Config Server
    url = os.environ.get("CONFIG_SERVER_URL", "http://localhost:8888").rstrip("/")
    for essai in range(1, tentatives + 1):  # essai 1, 2, 3, 4, 5
        try:  # on essaie
            # la demande ; attend 3 secondes maximum
            reponse = requests.get(f"{url}/{application}/{profil}", timeout=3)
            reponse.raise_for_status()  # SI le code est une erreur, on va dans "except"
            props = {}  # un dictionnaire vide pour les réglages
            # Le premier "propertySource" est le plus specifique : on fusionne a l'envers pour qu'il gagne
            # pour chaque feuille, en finissant par la sienne
            for source in reversed(reponse.json().get("propertySources", [])):
                props.update(source.get("source", {}))  # on ajoute ses réglages (le dernier écrit gagne)
            # on le note dans la console
            log.warning("Configuration chargee depuis le Config Server (%s, %d proprietes)", url, len(props))
            # on renvoie les réglages, avec les ${...} remplacés
            return {cle: _resoudre(val, props) for cle, val in props.items()}
        # SI le Config Server ne répond pas...
        except Exception as exc:  # Config Server optionnel, comme "optional:configserver:"
            # ...on le note
            log.warning("Config Server indisponible (essai %d/%d) : %s", essai, tentatives, exc)
            if essai < tentatives:  # SI il reste des essais...
                time.sleep(2)  # ...ALORS on attend 2 secondes
    return {}  # après 5 échecs : aucun réglage
