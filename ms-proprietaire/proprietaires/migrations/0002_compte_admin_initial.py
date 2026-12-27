"""Cree le premier compte ADMIN (sinon personne ne pourrait creer les comptes du personnel).

Mot de passe de DEVELOPPEMENT : variable ADMIN_PASSWORD (voir README). A changer en production.
"""
import os

from django.contrib.auth.hashers import make_password
from django.db import migrations


def creer_admin(apps, schema_editor):
    CompteStaff = apps.get_model("proprietaires", "CompteStaff")
    email = os.environ.get("ADMIN_EMAIL", "admin@medicarnet.tn")
    if not CompteStaff.objects.filter(email=email).exists():
        CompteStaff.objects.create(
            email=email, nom="Admin", prenom="MediCarnet", role="ADMIN",
            mot_de_passe=make_password(os.environ.get("ADMIN_PASSWORD", "Admin@MediCarnet2026")))


class Migration(migrations.Migration):
    dependencies = [("proprietaires", "0001_initial")]
    operations = [migrations.RunPython(creer_admin, migrations.RunPython.noop)]
