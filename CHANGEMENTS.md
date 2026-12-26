# Changements — Oumaima (ms-veterinaire et intégration)

## Ajouts
| Quoi | Où |
|---|---|
| Désactiver / réactiver un vétérinaire (ADMIN) | `PUT /api/veterinaires/{id}/desactivation` et `/activation` |
| Modifier / supprimer un horaire | `PUT` et `DELETE /api/veterinaires/{id}/horaires/{horaireId}` |
| Modifier / supprimer une absence | `PUT` et `DELETE /api/veterinaires/{id}/absences/{absenceId}` |
| 409 si deux horaires se chevauchent | `VeterinaireService.verifierHoraire` |
| Un vétérinaire gère seulement son planning (403 sinon) | `web/ControleAcces.java` |
| Tests JUnit | `src/test` (17 tests) |

## Corrections
- Les horaires sont triés du lundi au dimanche.
- Le Dr Ben Salah est absent les 4 prochains mercredis, vérifié à chaque démarrage.
- `docker-compose.yml` : les ports 8081 et 8084 ne sont plus ouverts sur le PC.
- `prometheus.yml` : `ms-proprietaire` est surveillé.

## À savoir
- La règle « seulement son planning » a besoin de la nouvelle version de Mahmoud (en-tête `X-Veterinaire-Id`). Avec son ancienne version, un vétérinaire reçoit toujours 403.
- Désactiver un vétérinaire le retire de la recherche. Son compte de connexion se désactive à part : `PUT /api/comptes/{id}/desactivation`.

## Tester
    cd ms-veterinaire
    .\mvnw.cmd test

# Changements — Mahmoud (ms-proprietaire et Gateway)

## Corrections
- Inscription avec l'email d'un membre du personnel : 409. Avant, elle bloquait la connexion de l'admin.
- Deux inscriptions au même moment avec le même email : 409 au lieu de 500.
- Seuls le propriétaire et l'ADMIN peuvent désactiver un compte propriétaire.

## Ajouts
- Le JWT d'un vétérinaire contient `veterinaireId`. La Gateway le transmet dans `X-Veterinaire-Id`.
- Règles de rôles pour les nouvelles routes de ms-veterinaire (`ReglesAcces.java`).
- La Gateway refuse les chemins contenant `;` (400) et les règles acceptent tout identifiant, pas seulement des chiffres.
- Métriques : `/actuator/prometheus`.
- Tests : 11 pour Django, 6 pour la Gateway.

## À faire de ton côté
1. Installer la nouvelle dépendance : `.venv\Scripts\pip install -r requirements.txt`
2. Pour créer un compte VETERINAIRE, donner `veterinaire_id` (l'id de sa fiche dans ms-veterinaire).

## Tester
    cd ms-proprietaire
    .venv\Scripts\python manage.py test
    cd ..\gateway
    .\mvnw.cmd test

## 25 décembre 2026 (version simple, commentée)
- `ReglesAcces.java` : `record`, `stream` et `Pattern` remplacés par des `if` simples. Mêmes règles (1197 cas comparés, 0 différence).
- `ServiceIndisponibleHandler.java` et `JwtAuthentificationFilter.java` : écriture plus simple, même comportement.
- Tous les fichiers sont commentés ligne par ligne, avec une histoire. Le code Python n'a pas changé (11 tests sur 11).
- `config/eureka.py` : sur le PC, inscription avec `localhost` (avant : une mauvaise carte réseau pouvait être choisie, et la Gateway répondait 503). Dans Docker, rien ne change.

# Changements — 26 décembre 2026 (2 corrections)

## Ajouts
| Quoi | Où |
|---|---|
| 3 tests sur les pannes | `gateway/.../ServiceIndisponibleHandlerTest.java` |

## Corrections
- **Service arrêté** : la Gateway pouvait répondre 500 après 14 secondes au premier appel. Maintenant elle répond 503 en 2 secondes (`ServiceIndisponibleHandler.java` et `connect-timeout` dans `config-repo/gateway.properties`).
- **Démarrage après un `git clone`** : le Config Server répondait 500, car `config-repo` n'était pas un dépôt Git. Dans Docker, il lit maintenant ce dossier directement (profil `native` dans `docker-compose.yml`). Dans IntelliJ, rien ne change.
