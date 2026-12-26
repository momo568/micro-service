# Changements — Fares (ms-animal), 25 décembre 2026

## 1. Le docteur signe avec SON numéro
- Avant : `veterinaireId` était lu dans la demande. Karim pouvait signer avec le numéro d'Amira.
- Maintenant : il vient de l'en-tête `X-Veterinaire-Id`, mis par la Gateway à partir du JWT.

| Cas | Résultat |
|---|---|
| Karim (2) n'écrit pas de numéro | 201, signé par 2 |
| Karim (2) écrit 2 | 201, signé par 2 |
| Karim (2) écrit 1 | 403 |
| Compte vétérinaire sans fiche | 403 |
| Appel interne sans rôle | le numéro écrit est gardé (400 s'il manque) |

Vaccinations et consultations. Fichiers : `Utilisateur` (méthode `numeroVeterinaire`), `AnimalService`,
`AnimalController`, `VaccinationRequest`, `ConsultationRequest`.

## 2. Plus de `record`
- Tous les `record` sont devenus des classes simples avec Lombok (`@Getter`, `@Setter`, constructeurs).
- Le JSON garde les mêmes noms de champs : rien ne change pour ms-rendezvous ni pour Kafka.
- `pom.xml` : ajout de Lombok. `ErreurResponse` est maintenant dans le dossier `dto`.
- `integration/HistoriqueAnimal.java` (pour Mohamed Amine) : même changement, il lui faut Lombok.

## 3. Tests
- 2 nouveaux tests dans `AnimalApiTest` : 6 au total.
- Postman : en-tête `X-Veterinaire-Id` ajouté, et une nouvelle requête « 9 bis » (403).

## Vérifié / à vérifier
- Vérifié : le code compile avec Lombok (types Spring simulés), et la règle du numéro donne les 6 bons résultats.
- À vérifier sur ton PC : lancer `AnimalApiTest` dans IntelliJ. Les 6 tests doivent être verts.
