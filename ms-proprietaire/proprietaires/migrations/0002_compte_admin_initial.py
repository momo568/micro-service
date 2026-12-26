# ------------------------------------------------------------
# RÔLE  : créer le premier admin.
# HISTOIRE : seul un admin peut créer un admin. Mais qui crée le PREMIER ?
#   -> ce fichier, tout seul, au premier démarrage.
# IMAGE : la même idée que DonneesInitiales chez Oumaima.
# ------------------------------------------------------------
"""Cree le premier compte ADMIN (sinon personne ne pourrait creer les comptes du personnel).

Mot de passe de DEVELOPPEMENT : variable ADMIN_PASSWORD (voir README). A changer en production.
"""
import os  # lit les variables d'environnement

from django.contrib.auth.hashers import make_password  # hache un mot de passe
from django.db import migrations  # les outils des étapes


def creer_admin(apps, schema_editor):  # crée l'admin
    CompteStaff = apps.get_model("proprietaires", "CompteStaff")  # la table du personnel
    email = os.environ.get("ADMIN_EMAIL", "admin@medicarnet.tn")  # son email
    if not CompteStaff.objects.filter(email=email).exists():  # SI il n'existe pas encore...
        CompteStaff.objects.create(  # ...ALORS on le crée
            email=email, nom="Admin", prenom="MediCarnet", role="ADMIN",  # ses informations
            # son mot de passe, haché
            mot_de_passe=make_password(os.environ.get("ADMIN_PASSWORD", "Admin@MediCarnet2026")))


class Migration(migrations.Migration):  # une étape de construction
    dependencies = [("proprietaires", "0001_initial")]  # après la création des tables
    # lance creer_admin ; noop = rien à faire pour revenir en arrière
    operations = [migrations.RunPython(creer_admin, migrations.RunPython.noop)]
