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
