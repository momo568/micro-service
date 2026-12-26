#!/usr/bin/env python
# ------------------------------------------------------------
# RÔLE  : le bouton ON de Django (comme la classe Application de Spring).
#   python manage.py runserver 8081 -> démarre le service
#   python manage.py migrate        -> crée les tables
#   python manage.py test           -> lance les tests
# ------------------------------------------------------------
import os  # lit les variables d'environnement
import sys  # lit les mots tapés dans la commande


def main():  # la fonction principale
    os.environ.setdefault("DJANGO_SETTINGS_MODULE", "config.settings")  # où sont les réglages ?
    from django.core.management import execute_from_command_line  # l'outil de Django
    execute_from_command_line(sys.argv)  # exécute la commande tapée


if __name__ == "__main__":  # SI on lance ce fichier directement...
    main()  # ...ALORS on démarre
