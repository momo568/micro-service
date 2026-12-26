# MediCarnet Vet — Architecture microservices

Carnet de santé numérique, historique médical et prise de rendez-vous pour animaux de compagnie.

## Contenu de ce dossier

| Dossier | Rôle | Port | Responsable |
|---|---|---|---|
| `front` | Site web (Vue.js 3, servi par nginx) : `http://localhost:3000` | 3000 | Équipe |
| `config-server` | Spring Cloud Config Server (lit `config-repo`) | 8888 | Oumaima |
| `config-repo` | Configuration externalisée de tous les services | — | Oumaima |
| `eureka-server` | Annuaire des services (découverte, load balancing) | 8761 | Oumaima |
| `gateway` | API Gateway : point d'entrée unique, **sécurité JWT et rôles** | 8080 | Mahmoud |
| `ms-proprietaire` | Propriétaires, inscription, connexion (JWT) — **Django** | 8081 | Mahmoud |
| `ms-animal` | Carnet de santé, vaccins, producteur Kafka | 8082 | Fares |
| `ms-rendezvous` | Rendez-vous, liste d'attente, rappels (consommateur Kafka) | 8083 | Mohamed Amine |
| `ms-veterinaire` | Vétérinaires, horaires, absences, disponibilités | 8084 | Oumaima |
| Kafka | Topics `vaccin-effectue` et `vaccin-effectue.DLT` | 9092 | Oumaima |
| Kafka UI | Supervision Kafka (topics, retard des consommateurs) | 8090 | Oumaima |
| Prometheus | Métriques (gateway, ms-proprietaire, ms-veterinaire, eureka) | 9090 | Oumaima |
| Zipkin | Traçage de bout en bout d'une requête | 9411 | Oumaima |
| `supervision` | Configuration de Prometheus | — | Oumaima |

## Lancer tout le système (une seule commande)

```powershell
git clone https://github.com/momo568/micro-service.git
cd micro-service
docker compose up --build -d
```

Rien d'autre à préparer.

Ordre de démarrage, garanti par les healthchecks :

1. **Config Server**.
2. **Eureka**, **Kafka** et les bases **MySQL**. `kafka-init` crée ensuite les topics.
3. **ms-proprietaire**, **ms-veterinaire**, **ms-animal** et **ms-rendezvous**.
4. **Gateway**, puis le **front**.

| Pour… | Commande |
|---|---|
| Voir l'état des conteneurs | `docker compose ps` |
| Voir les logs d'un service | `docker compose logs -f gateway` |
| Arrêter tous les conteneurs | `docker compose stop` |
| Supprimer les conteneurs (les bases MySQL sont gardées dans des volumes) | `docker compose down` |

## Le site web (`front`)

Le site appelle seulement la Gateway. nginx donne les pages et transmet `/api/...` à la Gateway : le navigateur utilise une seule adresse, donc il n'y a pas de problème de CORS.

| Rôle | Ce qu'il peut faire sur le site |
|---|---|
| Propriétaire | Créer un compte, se connecter, voir et modifier sa fiche, ajouter ses animaux, voir les vaccins et les rappels |
| Vétérinaire | Voir le planning, annuler un rendez-vous, enregistrer un vaccin (le rappel passe par Kafka) |
| Secrétaire | Voir le planning, annuler un rendez-vous |
| Admin | Voir le planning, créer le compte d'un vétérinaire |

La liste « Appels à la Gateway » montre quel microservice répond, avec le code HTTP et la durée.

Le lien « Docteurs » est vide pour le moment : la recherche des docteurs et les créneaux libres seront ajoutés par Oumaima.

## Lancer en local depuis IntelliJ (sans Docker)

Ici, le Config Server lit `config-repo` comme un dépôt Git. À faire une seule fois :

```powershell
cd config-repo
git init -b master
git add .
git commit -m "config"
```

Indique ensuite son adresse au Config Server avec la variable `CONFIG_REPO_URI`, par exemple `file:///C:/projets/micro-service/config-repo`.

Lance les services dans cet ordre :

1. **ConfigServerApplication** (8888).
2. **EurekaServerApplication** (8761).
3. **MsVeterinaireApplication** (8084). La base est H2 en mémoire : `http://localhost:8084/h2`.
4. **ms-proprietaire** (Django, base SQLite). Lance-le dans un terminal :
   ```powershell
   cd ms-proprietaire
   .venv\Scripts\activate
   python manage.py migrate
   python manage.py runserver 8081
   ```
   Si `.venv` n'existe pas, crée-le d'abord :
   ```powershell
   py -3.13 -m venv .venv
   .venv\Scripts\pip install -r requirements.txt
   ```
5. **GatewayApplication** (8080).

## Sécurité (Gateway + ms-proprietaire)

- `ms-proprietaire` signe un JWT (HS256) à la connexion. La Gateway vérifie la signature, l'expiration et le rôle **avant** de router la requête.
- La clé `jwt.secret` est fournie par le Config Server (`config-repo/application.properties`). En production, on la remplace par la variable `JWT_SECRET`.
- La Gateway transmet l'appelant aux microservices dans les en-têtes `X-User-Id` et `X-User-Role`. Pour un vétérinaire, elle ajoute `X-Veterinaire-Id` : c'est l'identifiant de sa fiche dans ms-veterinaire (`veterinaire_id` du compte). Elle supprime ces en-têtes s'ils viennent du client.
- Les mots de passe sont hachés (PBKDF2) et ne sont jamais stockés en clair.
- Dans Docker, seuls la Gateway et les outils sont ouverts sur le PC. ms-proprietaire et ms-veterinaire ne sont pas joignables directement (8081, 8084).
- Un email est unique pour tous les comptes, propriétaires et personnel.
- Chaque accès est journalisé, par la Gateway et par ms-proprietaire.

### Routes publiques (sans JWT)

| Route | Rôle |
|---|---|
| `POST /api/proprietaires` | Inscription d'un propriétaire |
| `POST /api/auth/login` | Connexion : renvoie `{ token, type, expiresIn, role, id }` |

### Rôles exigés

| Route | Rôles |
|---|---|
| `/api/comptes/**` | ADMIN |
| `POST /api/veterinaires` | ADMIN |
| `PUT /api/veterinaires/{id}/desactivation` et `/activation` | ADMIN |
| `POST`, `PUT`, `DELETE` sur `/api/veterinaires/{id}/absences` et `/horaires` | VETERINAIRE (seulement son planning), SECRETAIRE, ADMIN |
| `DELETE /api/proprietaires/{id}` | PROPRIETAIRE (seulement son compte), ADMIN |
| `GET /api/proprietaires?email=` | VETERINAIRE, SECRETAIRE, ADMIN |
| `POST /api/animaux/{id}/vaccinations` et `/consultations` | VETERINAIRE |
| Toutes les autres routes | Tout utilisateur connecté |

En plus, un PROPRIÉTAIRE ne peut lire ou modifier que **sa propre** fiche : ms-proprietaire répond 403 sinon.

### Compte administrateur de développement

Ce compte est créé automatiquement au premier démarrage, par la migration `0002`. Il sert à créer les comptes vétérinaire et secrétaire.

- Email : `admin@medicarnet.tn`
- Mot de passe : `Admin@MediCarnet2026`

On peut les changer avec les variables `ADMIN_EMAIL` et `ADMIN_PASSWORD`, à définir avant la première migration. **Ce sont des valeurs de test, à changer en production.**

## Observabilité

- **Traçage** : la Gateway et ms-veterinaire utilisent Micrometer Tracing (Brave) et envoient leurs traces à Zipkin (`http://localhost:9411` dans Docker). Le même `traceId` apparaît :
  - dans les logs de la Gateway ;
  - dans les logs du microservice appelé ;
  - dans le journal d'accès de ms-proprietaire (Django), sous la forme `[traceId=...]`, grâce à l'en-tête W3C `traceparent`.

  Sans Zipkin (en local), le `traceId` est quand même propagé et affiché.
- **Métriques** : `/actuator/prometheus`, collectées par Prometheus (`http://localhost:9090`).
- **Kafka** : Kafka UI (`http://localhost:8090`) montre les topics et le retard des consommateurs.
- **Service en panne** : la Gateway essaie de se connecter pendant 2 secondes au maximum (`connect-timeout`), puis renvoie un `503` avec un message clair, par exemple « Le service ms-animal est temporairement indisponible ». Elle ajoute aussi l'en-tête `Retry-After: 30`.

## API

### ms-proprietaire (Django)

| Méthode | Chemin | Réponses |
|---|---|---|
| POST | `/api/proprietaires` | 201 si créé, 400 si données invalides, 409 si l'email est déjà utilisé |
| GET | `/api/proprietaires/{id}` | 200, 403, 404 |
| PUT | `/api/proprietaires/{id}` | 200, 400, 403, 404 |
| GET | `/api/proprietaires?email=` | 200, avec une liste |
| DELETE | `/api/proprietaires/{id}` | 200 : désactivation logique, la fiche est conservée |
| POST | `/api/auth/login` | 200 avec le JWT, 401 avec un message générique |
| POST / GET | `/api/comptes` | Comptes du personnel (ADMIN) |
| PUT | `/api/comptes/{id}/desactivation` | Désactiver un compte du personnel |
| GET | `/actuator/health` | État du service et de sa base |

### ms-veterinaire

| Méthode | Chemin | Réponses |
|---|---|---|
| GET | `/api/veterinaires?specialite=CANINE` | Vétérinaires actifs, avec filtre facultatif par spécialité |
| GET | `/api/veterinaires/{id}` | 200, 404 |
| GET | `/api/veterinaires/{id}/disponibilites?date=AAAA-MM-JJ` | Créneaux = horaires du jour moins les absences. Une liste vide accompagnée d'un message signifie qu'il n'y a aucune disponibilité |
| POST | `/api/veterinaires` | 201, 400, 409 si le numéro d'ordre existe déjà |
| PUT | `/api/veterinaires/{id}/desactivation` et `/activation` | 200, 404. Un vétérinaire désactivé disparaît de la recherche |
| GET / POST | `/api/veterinaires/{id}/horaires` | Horaires du vétérinaire, du lundi au dimanche. 409 si chevauchement |
| PUT / DELETE | `/api/veterinaires/{id}/horaires/{horaireId}` | 200 / 204, 403, 404 |
| GET / POST | `/api/veterinaires/{id}/absences` | Absences du vétérinaire |
| PUT / DELETE | `/api/veterinaires/{id}/absences/{absenceId}` | 200 / 204, 403, 404 |

Au démarrage, la base contient 3 vétérinaires (CANINE, FELINE, NAC), qui travaillent du lundi au vendredi. Le Dr Ben Salah (CANINE) est absent les 4 mercredis suivants (vérifié à chaque démarrage).

La durée d'un créneau est fixée par `medicarnet.creneau.duree-minutes` (30 min) dans `config-repo/ms-veterinaire.properties`.

## Tests d'API

Importe `postman/MediCarnet-Vet.postman_collection.json` dans Postman, puis lance les requêtes **dans l'ordre**. La requête de connexion enregistre automatiquement le jeton dans une variable de la collection.

Tests automatiques, sans Docker ni base MySQL :

```powershell
cd ms-veterinaire
.\mvnw.cmd test
cd ..\gateway
.\mvnw.cmd test
cd ..\ms-proprietaire
.venv\Scripts\python manage.py test
```

## À savoir

- **Après une modification de `config-repo`**, il faut redémarrer le service concerné. Dans Docker, le Config Server lit le dossier directement. Dans IntelliJ, il faut d'abord **commiter** la modification (`git add . && git commit`).
