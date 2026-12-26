# ------------------------------------------------------------
# RÔLE  : l'examen du service de Mahmoud (11 tests).
# ASTUCE : assertEqual(a, b) = "je veux que a soit égal à b".
# ------------------------------------------------------------
"""Tests de ms-proprietaire : python manage.py test (base SQLite temporaire, sans Docker)."""
from unittest.mock import patch  # remplace une fonction pendant un test

import jwt  # lit les badges
from django.test import TestCase, override_settings  # les outils de test de Django
from rest_framework.test import APIClient  # un faux client qui envoie des demandes

from . import views  # le fichier à tester
from .models import CompteStaff, Proprietaire  # nos tables

CLE = "cle-de-test-suffisamment-longue-pour-hs256-0123456789"  # une clé seulement pour les tests
# le compte admin de départ
ADMIN = {"email": "admin@medicarnet.tn", "mot_de_passe": "Admin@MediCarnet2026"}


@override_settings(JWT_SECRET=CLE)  # utilise la clé de test
class ProprietaireTests(TestCase):  # la classe de test
    def setUp(self):  # lancé avant chaque test (comme @BeforeEach)
        self.client = APIClient()  # le faux client
        self.client.raise_request_exception = False  # donne la réponse 500 au lieu d'arrêter le test

    def inscrire(self, email="mahmoud@test.tn", **champs):  # aide : inscrire quelqu'un
        # les données de départ
        donnees = {"nom": "Chouikha", "prenom": "Mahmoud", "email": email, "telephone": "+216 20 123 456",
                   "mot_de_passe": "MotDePasse123", **champs}  # on peut changer des champs
        # envoie la demande
        return self.client.post("/api/proprietaires", donnees, format="json")

    def connecter(self, email, mot_de_passe):  # aide : se connecter
        # envoie la demande
        return self.client.post("/api/auth/login", {"email": email, "mot_de_passe": mot_de_passe}, format="json")

    def test_inscription_sans_mot_de_passe_en_clair(self):  # TEST : le mot de passe est-il caché ?
        reponse = self.inscrire()  # on s'inscrit
        self.assertEqual(reponse.status_code, 201)  # 201 = créé
        self.assertNotIn("mot_de_passe", reponse.json())  # la réponse ne montre pas le mot de passe
        # dans la base, il est haché
        self.assertNotEqual(Proprietaire.objects.get().mot_de_passe, "MotDePasse123")

    def test_email_deja_utilise(self):  # TEST : deux fois le même email
        self.inscrire()  # première fois
        # deuxième fois, en majuscules : 409
        self.assertEqual(self.inscrire("MAHMOUD@test.tn").status_code, 409)

    def test_donnees_invalides(self):  # TEST : un email mal écrit
        self.assertEqual(self.inscrire("pas-un-email").status_code, 400)  # 400

    def test_email_du_personnel_refuse_a_l_inscription(self):  # TEST : prendre l'email de l'admin
        """Avant : l'inscription avec l'email de l'admin l'empechait de se connecter."""
        self.assertEqual(self.inscrire(ADMIN["email"]).status_code, 409)  # 409 : refusé
        # l'admin peut toujours se connecter
        self.assertEqual(self.connecter(**ADMIN).json()["role"], "ADMIN")

    def test_deux_inscriptions_simultanees(self):  # TEST : deux inscriptions au même moment
        """La verification ne voit pas encore l'autre inscription : la contrainte de la base renvoie 409, pas 500."""
        self.inscrire()  # la première
        # on fait comme si la vérification n'avait rien vu
        with patch.object(views, "_email_deja_utilise", return_value=False):
            self.assertEqual(self.inscrire().status_code, 409)  # la base refuse quand même : 409

    def test_connexion_et_contenu_du_jeton(self):  # TEST : la connexion et le badge
        identifiant = self.inscrire().json()["id"]  # on s'inscrit
        # on se connecte et on prend le badge
        jeton = self.connecter("mahmoud@test.tn", "MotDePasse123").json()["token"]
        contenu = jwt.decode(jeton, CLE, algorithms=["HS256"])  # on lit le badge
        # bon numéro, bon rôle
        self.assertEqual((contenu["sub"], contenu["role"]), (str(identifiant), "PROPRIETAIRE"))
        self.assertNotIn("veterinaireId", contenu)  # un client n'a pas de fiche de docteur
        # mauvais mot de passe : 401
        self.assertEqual(self.connecter("mahmoud@test.tn", "faux").status_code, 401)

    def test_jeton_veterinaire_contient_sa_fiche(self):  # TEST : le badge d'un docteur
        # un compte de docteur
        compte = {"email": "veto@test.tn", "nom": "Ben Salah", "prenom": "Amira", "role": "VETERINAIRE",
                  "veterinaire_id": 7, "mot_de_passe": "Veterinaire123"}  # sa fiche est la numéro 7
        # 201 = créé
        self.assertEqual(self.client.post("/api/comptes", compte, format="json").status_code, 201)
        # elle se connecte
        jeton = self.connecter("veto@test.tn", "Veterinaire123").json()["token"]
        # le badge contient bien 7
        self.assertEqual(jwt.decode(jeton, CLE, algorithms=["HS256"])["veterinaireId"], 7)

    def test_fiche_d_un_autre_proprietaire(self):  # TEST : regarder la fiche d'un autre
        pk = self.inscrire().json()["id"]  # la fiche d'un client
        # le client 999 essaie de la voir
        reponse = self.client.get(f"/api/proprietaires/{pk}", headers={"X-User-Id": "999", "X-User-Role": "PROPRIETAIRE"})
        self.assertEqual(reponse.status_code, 403)  # 403

    def test_qui_peut_desactiver_un_proprietaire(self):  # TEST : qui peut fermer un compte ?
        pk = self.inscrire().json()["id"]  # un client
        for role in ("VETERINAIRE", "SECRETAIRE"):  # un docteur, puis une secrétaire
            # essaie de fermer le compte
            reponse = self.client.delete(f"/api/proprietaires/{pk}", headers={"X-User-Id": "1", "X-User-Role": role})
            self.assertEqual(reponse.status_code, 403)  # 403
        # l'admin essaie
        reponse = self.client.delete(f"/api/proprietaires/{pk}", headers={"X-User-Id": "1", "X-User-Role": "ADMIN"})
        self.assertEqual(reponse.status_code, 200)  # 200 : il peut
        # le client ne peut plus se connecter
        self.assertEqual(self.connecter("mahmoud@test.tn", "MotDePasse123").status_code, 401)

    def test_metriques_prometheus(self):  # TEST : les compteurs
        self.inscrire()  # une demande
        reponse = self.client.get("/actuator/prometheus")  # on ouvre la page des compteurs
        self.assertEqual(reponse.status_code, 200)  # 200
        # le compteur est bien là
        self.assertIn('http_server_requests_seconds_count{application="ms-proprietaire"', reponse.content.decode())

    def test_compte_admin_initial(self):  # TEST : le premier admin
        # il existe dans la base
        self.assertTrue(CompteStaff.objects.filter(email=ADMIN["email"], role="ADMIN").exists())
