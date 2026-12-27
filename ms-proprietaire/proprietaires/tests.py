"""Tests de ms-proprietaire : python manage.py test (base SQLite temporaire, sans Docker)."""
from unittest.mock import patch

import jwt
from django.test import TestCase, override_settings
from rest_framework.test import APIClient

from . import views
from .models import CompteStaff, Proprietaire

CLE = "cle-de-test-suffisamment-longue-pour-hs256-0123456789"
ADMIN = {"email": "admin@medicarnet.tn", "mot_de_passe": "Admin@MediCarnet2026"}


@override_settings(JWT_SECRET=CLE)
class ProprietaireTests(TestCase):
    def setUp(self):
        self.client = APIClient()
        self.client.raise_request_exception = False

    def inscrire(self, email="mahmoud@test.tn", **champs):
        donnees = {"nom": "Chouikha", "prenom": "Mahmoud", "email": email, "telephone": "+216 20 123 456",
                   "mot_de_passe": "MotDePasse123", **champs}
        return self.client.post("/api/proprietaires", donnees, format="json")

    def connecter(self, email, mot_de_passe):
        return self.client.post("/api/auth/login", {"email": email, "mot_de_passe": mot_de_passe}, format="json")

    def test_inscription_sans_mot_de_passe_en_clair(self):
        reponse = self.inscrire()
        self.assertEqual(reponse.status_code, 201)
        self.assertNotIn("mot_de_passe", reponse.json())
        self.assertNotEqual(Proprietaire.objects.get().mot_de_passe, "MotDePasse123")

    def test_email_deja_utilise(self):
        self.inscrire()
        self.assertEqual(self.inscrire("MAHMOUD@test.tn").status_code, 409)

    def test_donnees_invalides(self):
        self.assertEqual(self.inscrire("pas-un-email").status_code, 400)

    def test_email_du_personnel_refuse_a_l_inscription(self):
        """Avant : l'inscription avec l'email de l'admin l'empechait de se connecter."""
        self.assertEqual(self.inscrire(ADMIN["email"]).status_code, 409)
        self.assertEqual(self.connecter(**ADMIN).json()["role"], "ADMIN")

    def test_deux_inscriptions_simultanees(self):
        """La verification ne voit pas encore l'autre inscription : la contrainte de la base renvoie 409, pas 500."""
        self.inscrire()
        with patch.object(views, "_email_deja_utilise", return_value=False):
            self.assertEqual(self.inscrire().status_code, 409)

    def test_connexion_et_contenu_du_jeton(self):
        identifiant = self.inscrire().json()["id"]
        jeton = self.connecter("mahmoud@test.tn", "MotDePasse123").json()["token"]
        contenu = jwt.decode(jeton, CLE, algorithms=["HS256"])
        self.assertEqual((contenu["sub"], contenu["role"]), (str(identifiant), "PROPRIETAIRE"))
        self.assertNotIn("veterinaireId", contenu)
        self.assertEqual(self.connecter("mahmoud@test.tn", "faux").status_code, 401)

    def test_jeton_veterinaire_contient_sa_fiche(self):
        compte = {"email": "veto@test.tn", "nom": "Ben Salah", "prenom": "Amira", "role": "VETERINAIRE",
                  "veterinaire_id": 7, "mot_de_passe": "Veterinaire123"}
        self.assertEqual(self.client.post("/api/comptes", compte, format="json").status_code, 201)
        jeton = self.connecter("veto@test.tn", "Veterinaire123").json()["token"]
        self.assertEqual(jwt.decode(jeton, CLE, algorithms=["HS256"])["veterinaireId"], 7)

    def test_fiche_d_un_autre_proprietaire(self):
        pk = self.inscrire().json()["id"]
        reponse = self.client.get(f"/api/proprietaires/{pk}", headers={"X-User-Id": "999", "X-User-Role": "PROPRIETAIRE"})
        self.assertEqual(reponse.status_code, 403)

    def test_qui_peut_desactiver_un_proprietaire(self):
        pk = self.inscrire().json()["id"]
        for role in ("VETERINAIRE", "SECRETAIRE"):
            reponse = self.client.delete(f"/api/proprietaires/{pk}", headers={"X-User-Id": "1", "X-User-Role": role})
            self.assertEqual(reponse.status_code, 403)
        reponse = self.client.delete(f"/api/proprietaires/{pk}", headers={"X-User-Id": "1", "X-User-Role": "ADMIN"})
        self.assertEqual(reponse.status_code, 200)
        self.assertEqual(self.connecter("mahmoud@test.tn", "MotDePasse123").status_code, 401)

    def test_metriques_prometheus(self):
        self.inscrire()
        reponse = self.client.get("/actuator/prometheus")
        self.assertEqual(reponse.status_code, 200)
        self.assertIn('http_server_requests_seconds_count{application="ms-proprietaire"', reponse.content.decode())

    def test_compte_admin_initial(self):
        self.assertTrue(CompteStaff.objects.filter(email=ADMIN["email"], role="ADMIN").exists())
