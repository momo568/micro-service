# ------------------------------------------------------------
# RÔLE  : vérifier ce qui ENTRE et choisir ce qui SORT.
# IMAGE : la même chose que les DTO chez Oumaima.
#   Cas 1 : ENTRÉE -> l'email est-il correct ? le mot de passe a-t-il 8 lettres ?
#   Cas 2 : SORTIE -> on ne montre JAMAIS le mot de passe
# ASTUCE : required=False = facultatif. Sinon, obligatoire (comme @NotBlank).
# ------------------------------------------------------------
from rest_framework import serializers  # les outils pour les DTO

# nos tables
from .models import CompteStaff, PreferenceNotification, Proprietaire, Role


class ProprietaireSerializer(serializers.ModelSerializer):  # SORTIE : la fiche d'un client
    """Lecture : le mot de passe n'est jamais renvoye."""
    class Meta:  # réglages
        model = Proprietaire  # à partir de la table Proprietaire
        # les champs montrés...
        fields = ["id", "nom", "prenom", "email", "telephone", "adresse",
                  "preference_notification", "actif", "date_creation"]  # ...et pas le mot de passe !


class InscriptionSerializer(serializers.Serializer):  # ENTRÉE : pour s'inscrire
    nom = serializers.CharField(max_length=100)  # obligatoire
    prenom = serializers.CharField(max_length=100)  # obligatoire
    # Pas de validateur d'unicite ici : un email deja pris renvoie 409 (et non 400) dans la vue
    email = serializers.EmailField()  # doit avoir la forme d'un email
    # 8 à 20 chiffres ou espaces, "+" possible au début
    telephone = serializers.RegexField(r"^\+?[0-9 ]{8,20}$", error_messages={"invalid": "Numero de telephone invalide"})
    # facultatif
    adresse = serializers.CharField(max_length=255, required=False, allow_blank=True, default="")
    # facultatif : EMAIL ou SMS
    preference_notification = serializers.ChoiceField(choices=PreferenceNotification.choices, required=False)
    # 8 caractères minimum ; jamais renvoyé
    mot_de_passe = serializers.CharField(min_length=8, write_only=True, trim_whitespace=False)


class ModificationSerializer(serializers.Serializer):  # ENTRÉE : pour modifier sa fiche (tout est facultatif)
    nom = serializers.CharField(max_length=100, required=False)  # facultatif
    prenom = serializers.CharField(max_length=100, required=False)  # facultatif
    # facultatif
    telephone = serializers.RegexField(r"^\+?[0-9 ]{8,20}$", required=False,
                                       # le message si le numéro est faux
                                       error_messages={"invalid": "Numero de telephone invalide"})
    # facultatif
    adresse = serializers.CharField(max_length=255, required=False, allow_blank=True)
    # facultatif
    preference_notification = serializers.ChoiceField(choices=PreferenceNotification.choices, required=False)


class ConnexionSerializer(serializers.Serializer):  # ENTRÉE : pour se connecter
    email = serializers.EmailField()  # son email
    mot_de_passe = serializers.CharField(trim_whitespace=False)  # son mot de passe


class CompteStaffSerializer(serializers.ModelSerializer):  # SORTIE : un compte du personnel
    class Meta:  # réglages
        model = CompteStaff  # à partir de la table CompteStaff
        # les champs montrés (sans le mot de passe)
        fields = ["id", "email", "nom", "prenom", "role", "veterinaire_id", "actif", "date_creation"]


class CreationCompteSerializer(serializers.Serializer):  # ENTRÉE : pour créer un compte du personnel
    email = serializers.EmailField()  # son email
    nom = serializers.CharField(max_length=100)  # son nom
    prenom = serializers.CharField(max_length=100)  # son prénom
    # un de ces 3 rôles
    role = serializers.ChoiceField(choices=[Role.VETERINAIRE, Role.SECRETAIRE, Role.ADMIN])
    # pour un docteur : le numéro de sa fiche
    veterinaire_id = serializers.IntegerField(required=False, allow_null=True)
    # 8 caractères minimum
    mot_de_passe = serializers.CharField(min_length=8, write_only=True, trim_whitespace=False)
