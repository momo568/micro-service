# ------------------------------------------------------------
# RÔLE  : les tables de la base.
# IMAGE : la même chose que les entités (@Entity) chez Oumaima.
# HISTOIRE : il y a 2 sortes de comptes.
#   Cas 1 : Sami, un client       -> table proprietaire
#   Cas 2 : Amira, Ines, l'admin  -> table compte_staff (le personnel)
# ASTUCE : models.Model = @Entity. unique=True = @Column(unique = true).
# ------------------------------------------------------------
from django.db import models  # les outils de Django pour les tables


class PreferenceNotification(models.TextChoices):  # les 2 choix possibles (comme un enum)
    EMAIL = "EMAIL", "Email"  # prévenir par email
    SMS = "SMS", "SMS"  # prévenir par SMS


class Proprietaire(models.Model):  # la table des clients, ex : Sami
    """Proprietaire d'animaux : compte client de la clinique."""
    nom = models.CharField(max_length=100)  # texte de 100 lettres maximum
    prenom = models.CharField(max_length=100)  # le prénom
    email = models.EmailField(unique=True)  # l'email ; 2 comptes ne peuvent pas avoir le même
    telephone = models.CharField(max_length=20)  # le téléphone
    adresse = models.CharField(max_length=255, blank=True, default="")  # l'adresse (facultative)
    preference_notification = models.CharField(  # comment le prévenir ?
        # EMAIL par défaut
        max_length=10, choices=PreferenceNotification.choices, default=PreferenceNotification.EMAIL)
    actif = models.BooleanField(default=True)  # true = compte ouvert, false = désactivé
    # Hachage PBKDF2 de Django : le mot de passe n'est jamais stocke en clair
    mot_de_passe = models.CharField(max_length=128)  # le mot de passe HACHÉ (illisible)
    date_creation = models.DateTimeField(auto_now_add=True)  # la date de création, écrite toute seule

    class Meta:  # réglages de la table
        db_table = "proprietaire"  # le nom de la table
        ordering = ["id"]  # trié par numéro

    def __str__(self):  # comme toString() en Java
        return f"{self.prenom} {self.nom} <{self.email}>"  # ex : Sami Ali <sami@test.tn>


class Role(models.TextChoices):  # les 4 rôles
    PROPRIETAIRE = "PROPRIETAIRE", "Proprietaire"  # le client
    VETERINAIRE = "VETERINAIRE", "Veterinaire"  # le docteur
    SECRETAIRE = "SECRETAIRE", "Secretaire"  # la secrétaire
    ADMIN = "ADMIN", "Administrateur"  # l'administrateur


class CompteStaff(models.Model):  # la table du personnel
    """Compte du personnel (veterinaire, secretaire, administrateur), cree par un administrateur."""
    email = models.EmailField(unique=True)  # son email, unique
    nom = models.CharField(max_length=100)  # son nom
    prenom = models.CharField(max_length=100)  # son prénom
    # son rôle : tous sauf PROPRIETAIRE
    role = models.CharField(max_length=20, choices=[c for c in Role.choices if c[0] != Role.PROPRIETAIRE])
    # Lien optionnel vers la fiche du veterinaire dans ms-veterinaire
    veterinaire_id = models.BigIntegerField(null=True, blank=True)  # le numéro de sa fiche chez Oumaima (seulement pour un docteur)
    actif = models.BooleanField(default=True)  # true = compte ouvert
    mot_de_passe = models.CharField(max_length=128)  # le mot de passe HACHÉ
    date_creation = models.DateTimeField(auto_now_add=True)  # la date de création

    class Meta:  # réglages de la table
        db_table = "compte_staff"  # le nom de la table
        ordering = ["id"]  # trié par numéro

    def __str__(self):  # comme toString() en Java
        return f"{self.role} {self.email}"  # ex : ADMIN admin@medicarnet.tn
