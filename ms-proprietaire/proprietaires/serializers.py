from rest_framework import serializers

from .models import CompteStaff, PreferenceNotification, Proprietaire, Role


class ProprietaireSerializer(serializers.ModelSerializer):
    """Lecture : le mot de passe n'est jamais renvoye."""
    class Meta:
        model = Proprietaire
        fields = ["id", "nom", "prenom", "email", "telephone", "adresse",
                  "preference_notification", "actif", "date_creation"]


class InscriptionSerializer(serializers.Serializer):
    nom = serializers.CharField(max_length=100)
    prenom = serializers.CharField(max_length=100)
    # Pas de validateur d'unicite ici : un email deja pris renvoie 409 (et non 400) dans la vue
    email = serializers.EmailField()
    telephone = serializers.RegexField(r"^\+?[0-9 ]{8,20}$", error_messages={"invalid": "Numero de telephone invalide"})
    adresse = serializers.CharField(max_length=255, required=False, allow_blank=True, default="")
    preference_notification = serializers.ChoiceField(choices=PreferenceNotification.choices, required=False)
    mot_de_passe = serializers.CharField(min_length=8, write_only=True, trim_whitespace=False)


class ModificationSerializer(serializers.Serializer):
    nom = serializers.CharField(max_length=100, required=False)
    prenom = serializers.CharField(max_length=100, required=False)
    telephone = serializers.RegexField(r"^\+?[0-9 ]{8,20}$", required=False,
                                       error_messages={"invalid": "Numero de telephone invalide"})
    adresse = serializers.CharField(max_length=255, required=False, allow_blank=True)
    preference_notification = serializers.ChoiceField(choices=PreferenceNotification.choices, required=False)


class ConnexionSerializer(serializers.Serializer):
    email = serializers.EmailField()
    mot_de_passe = serializers.CharField(trim_whitespace=False)


class CompteStaffSerializer(serializers.ModelSerializer):
    class Meta:
        model = CompteStaff
        fields = ["id", "email", "nom", "prenom", "role", "veterinaire_id", "actif", "date_creation"]


class CreationCompteSerializer(serializers.Serializer):
    email = serializers.EmailField()
    nom = serializers.CharField(max_length=100)
    prenom = serializers.CharField(max_length=100)
    role = serializers.ChoiceField(choices=[Role.VETERINAIRE, Role.SECRETAIRE, Role.ADMIN])
    veterinaire_id = serializers.IntegerField(required=False, allow_null=True)
    mot_de_passe = serializers.CharField(min_length=8, write_only=True, trim_whitespace=False)
