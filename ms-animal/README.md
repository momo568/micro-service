# ms-animal (port 8082)

Fiche et carnet de santé des animaux. Spring Boot 4.1.1, Java 21.

## Qui parle à qui

```
Client -> Gateway:8080 --(lb://ms-animal via Eureka)--> ms-animal:8082 --> animal_db
ms-rendezvous --(Feign : GET /api/animaux/{id}/historique)--> ms-animal
ms-animal --(Kafka : topic vaccin-effectue)--> ms-rendezvous (programme le rappel)
```

## 1. Lancer seul dans IntelliJ

1. File > Open > dossier `ms-animal` (IntelliJ détecte `pom.xml`). SDK du projet : Java 21.
2. Kafka, si l'infrastructure de l'équipe n'est pas lancée :
   `docker run -d --name kafka-local -p 9092:9092 apache/kafka:3.9.0`
3. Run > Edit Configurations > `MsAnimalApplication` > Program arguments : `--spring.profiles.active=local`
4. Lancer, puis importer `postman/ms-animal.postman_collection.json` et exécuter les requêtes dans l'ordre.
5. Voir l'événement :
   `docker exec -it kafka-local /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic vaccin-effectue --from-beginning --property print.key=true`

Tests : `mvn test` (H2, sans Kafka ni Eureka).

## 2. Brancher sur le projet d'équipe

1. Copier ce dossier dans `medicarnet-vet/ms-animal`.
2. Ajouter le contenu de `integration/config-repo-ms-animal-a-ajouter.properties` à `config-repo/ms-animal.properties`,
   puis **commiter** `config-repo`.
3. Démarrer l'infrastructure :
   `docker compose up -d config-server eureka-server kafka kafka-init ms-proprietaire ms-veterinaire gateway`
4. Lancer `MsAnimalApplication` **sans** le profil `local`.
5. Vérifier : MS-ANIMAL est UP sur http://localhost:8761, puis appeler http://localhost:8080/api/animaux avec un jeton.
   (Gateway dans Docker et service dans IntelliJ : si la Gateway répond 503, tester avec le service dans Docker.)
6. Docker : fusionner `integration/docker-compose-extrait.yml`, ajouter ms-animal au `depends_on` de la gateway et
   décommenter son job dans `supervision/prometheus.yml`.
7. Donner `integration/HistoriqueAnimal.java` à Mohamed Amine pour son client Feign.

La collection Postman appelle ms-animal directement et simule les en-têtes de la Gateway. À travers la Gateway, il faut
mettre `base` à `http://localhost:8080` et un vrai `jeton` du bon rôle pour chaque requête.

## 3. API

| Méthode et chemin | Rôles | Codes |
|---|---|---|
| POST /api/animaux | tous ; un propriétaire seulement pour lui-même | 201, 400, 403, 409 |
| GET /api/animaux/{id} | tous ; un propriétaire seulement ses animaux | 200, 403, 404 |
| GET /api/animaux/{id}/historique | propriétaire de l'animal, vétérinaire, appel interne | 200, 403, 404 |
| POST /api/animaux/{id}/vaccinations | vétérinaire | 201, 400, 403, 404, 409 |
| POST /api/animaux/{id}/consultations | vétérinaire | 201, 400, 403, 404, 409 |
| GET /api/animaux?proprietaireId= *(ajout)* | tous ; un propriétaire seulement les siens | 200, 403 |
| POST /api/animaux/{id}/allergies *(ajout)* | vétérinaire | 201, 400, 403, 404, 409 |
| PUT /api/animaux/{id}/archivage *(ajout)* | vétérinaire, secrétaire, admin | 200, 403, 404 |

**Qui signe ?** Pour un vétérinaire, `veterinaireId` vient de l'en-tête `X-Veterinaire-Id`, ajouté par la Gateway.
Il est facultatif dans la demande. S'il est écrit et différent, la réponse est 403. Un appel interne (sans rôle) doit l'écrire.

## 4. Si Kafka est en panne

La vaccination est d'abord enregistrée en base, puis l'événement est publié après le commit. Si l'envoi échoue, le client
reçoit quand même 201 et la vaccination garde `evenementPublie = false`. `RepriseEvenementsJob` la renvoie toutes les
60 s avec le même `idEvenement`, donc ms-rendezvous peut ignorer un doublon.

Écart avec la figure C.4 : elle envoie l'événement au topic DLT quand le broker est en panne. C'est impossible, car
le DLT est sur ce même broker. Le DLT sert au consommateur (ms-rendezvous) quand il n'arrive pas à traiter un message.
