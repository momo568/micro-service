"""Client du Spring Cloud Config Server pour Django.

Equivalent Python de `spring.config.import=optional:configserver:http://...` :
au demarrage, on lit GET {CONFIG_SERVER_URL}/{application}/{profil}
et on fusionne les fichiers renvoyes (le plus specifique gagne).
"""
import logging
import os
import re
import time

import requests

log = logging.getLogger(__name__)
_PLACEHOLDER = re.compile(r"\$\{([^}:]+)(?::([^}]*))?\}")


def _resoudre(valeur, props):
    """Remplace ${NOM:defaut} par la variable d'environnement NOM, une autre propriete, ou la valeur par defaut."""
    def remplacer(m):
        nom, defaut = m.group(1), m.group(2)
        if nom in os.environ:
            return os.environ[nom]
        if nom in props:
            return str(props[nom])
        return defaut if defaut is not None else m.group(0)
    return _PLACEHOLDER.sub(remplacer, str(valeur))


def charger_config(application, profil="default", tentatives=5):
    url = os.environ.get("CONFIG_SERVER_URL", "http://localhost:8888").rstrip("/")
    for essai in range(1, tentatives + 1):
        try:
            reponse = requests.get(f"{url}/{application}/{profil}", timeout=3)
            reponse.raise_for_status()
            props = {}
            # Le premier "propertySource" est le plus specifique : on fusionne a l'envers pour qu'il gagne
            for source in reversed(reponse.json().get("propertySources", [])):
                props.update(source.get("source", {}))
            log.warning("Configuration chargee depuis le Config Server (%s, %d proprietes)", url, len(props))
            return {cle: _resoudre(val, props) for cle, val in props.items()}
        except Exception as exc:  # Config Server optionnel, comme "optional:configserver:"
            log.warning("Config Server indisponible (essai %d/%d) : %s", essai, tentatives, exc)
            if essai < tentatives:
                time.sleep(2)
    return {}
