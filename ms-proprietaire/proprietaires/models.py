from django.db import models


class PreferenceNotification(models.TextChoices):
    EMAIL = "EMAIL", "Email"
    SMS = "SMS", "SMS"


class Proprietaire(models.Model):
    """Proprietaire d'animaux : compte client de la clinique."""
    nom = models.CharField(max_length=100)
    prenom = models.CharField(max_length=100)
    email = models.EmailField(unique=True)
    telephone = models.CharField(max_length=20)
    adresse = models.CharField(max_length=255, blank=True, default="")
    preference_notification = models.CharField(
        max_length=10, choices=PreferenceNotification.choices, default=PreferenceNotification.EMAIL)
    actif = models.BooleanField(default=True)
    # Hachage PBKDF2 de Django : le mot de passe n'est jamais stocke en clair
    mot_de_passe = models.CharField(max_length=128)
    date_creation = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "proprietaire"
        ordering = ["id"]

    def __str__(self):
        return f"{self.prenom} {self.nom} <{self.email}>"


class Role(models.TextChoices):
    PROPRIETAIRE = "PROPRIETAIRE", "Proprietaire"
    VETERINAIRE = "VETERINAIRE", "Veterinaire"
    SECRETAIRE = "SECRETAIRE", "Secretaire"
    ADMIN = "ADMIN", "Administrateur"


class CompteStaff(models.Model):
    """Compte du personnel (veterinaire, secretaire, administrateur), cree par un administrateur."""
    email = models.EmailField(unique=True)
    nom = models.CharField(max_length=100)
    prenom = models.CharField(max_length=100)
    role = models.CharField(max_length=20, choices=[c for c in Role.choices if c[0] != Role.PROPRIETAIRE])
    # Lien optionnel vers la fiche du veterinaire dans ms-veterinaire
    veterinaire_id = models.BigIntegerField(null=True, blank=True)
    actif = models.BooleanField(default=True)
    mot_de_passe = models.CharField(max_length=128)
    date_creation = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "compte_staff"
        ordering = ["id"]

    def __str__(self):
        return f"{self.role} {self.email}"
