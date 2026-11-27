# Gestion des blocs et des chambres

Projet individuel du DS **Architecture des composants**, issu du module Bloc du projet **GL5-G5-foyer**. Il met en œuvre une architecture microservices pour créer des blocs et des chambres, affecter des chambres à un bloc et vérifier leur rattachement.

## Scénario métier

1. Créer un bloc et deux chambres.
2. Consulter les chambres et relever leur `blocId` initial.
3. Envoyer une demande d’affectation avec l’identifiant du bloc et les identifiants des deux chambres.
4. Vérifier que l’API renvoie `204 No Content`.
5. Relire les deux chambres et vérifier que leur `blocId` correspond à l’identifiant du bloc.

`bloc-service` vérifie l’existence du bloc et appelle `chambre-service` en REST. `chambre-service` enregistre le rattachement dans sa base MySQL. Chaque service métier possède sa propre base.

## Architecture

```mermaid
flowchart TD
    Client["Frontend ou Postman"] --> Gateway["API Gateway"]
    Gateway --> Bloc["bloc-service"]
    Gateway --> Chambre["chambre-service"]
    Bloc -->|Affectation REST| Chambre
    Bloc --> BlocDB[("bloc_db")]
    Chambre --> ChambreDB[("chambre_db")]
    Gateway -.-> Eureka["Eureka"]
    Bloc -.-> Eureka
    Chambre -.-> Eureka
    Gateway -.-> Config["Config Server"]
    Bloc -.-> Config
    Chambre -.-> Config
```

| Composant | Port local | Rôle |
|---|---:|---|
| `config-server` | `8888` | Fournit la configuration centralisée |
| `discovery-server` | `8761` | Enregistre les services et leurs instances |
| `api-gateway` | `8080` | Route les requêtes et applique Basic Auth |
| `bloc-service` | `8081` | Gère les blocs et orchestre l’affectation |
| `chambre-service` | `8082`, `8083` en option | Gère les chambres et leur rattachement |
| MySQL Bloc / Chambre | `3307` / `3308` | Stocke `bloc_db` et `chambre_db` |
| Frontend | `3000` | Fournit les espaces **Blocs** et **Chambres** |
| Prometheus / Grafana / Zipkin | `9091` / `3001` / `9411` | Collecte, visualise et trace l’activité |
| Axon Server | `8024` / `8124` | Interface web et connexion applicative pour CQRS |

## Démarrage local

**Prérequis** — Java 17, Maven, Docker Desktop, Git et Postman. Node.js 20 ou plus récent est nécessaire pour le frontend.

```powershell
git clone https://github.com/ChaymaSebri/foyer-microservices.git
cd foyer-microservices
```

### 1. Préparer MySQL et Axon Server

Préparer deux conteneurs MySQL avec des volumes distincts. Publier `3307:3306` pour `bloc_db` et `3308:3306` pour `chambre_db`. Définir `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` et `MYSQL_ROOT_PASSWORD` à la création de chaque conteneur.

Si les conteneurs existent déjà, les redémarrer avec :

```powershell
docker start bloc-mysql chambre-mysql
```

Démarrer également Axon Server avant `bloc-service`, avec les ports `8024` et `8124` accessibles localement.

### 2. Démarrer les applications Spring Boot

Ouvrir un terminal par module. Depuis le dossier du module, lancer `mvn spring-boot:run`.

| Ordre | Module | Vérification ou variables à définir |
|---:|---|---|
| 1 | `discovery-server` | Ouvrir `http://localhost:8761` |
| 2 | `config-server` | Vérifier `http://localhost:8888/api-gateway/default` |
| 3 | `bloc-service` | `BLOC_DB_USER`, `BLOC_DB_PASSWORD` |
| 4 | `chambre-service` | `CHAMBRE_DB_USER`, `CHAMBRE_DB_PASSWORD` |
| 5 | `api-gateway` | `GATEWAY_USER`, `GATEWAY_PASSWORD` |

Définir les variables dans le terminal qui lance le module. Les identifiants des services métier doivent correspondre à ceux des conteneurs MySQL. Conserver les mots de passe hors du dépôt.

### 3. Lancer le frontend

Depuis la racine du dépôt, ouvrir un nouveau terminal :

```powershell
cd frontend
npm start
```

Ouvrir `http://127.0.0.1:3000`, saisir les identifiants de la Gateway et cliquer sur **Tester la connexion**. Utiliser **Blocs** pour créer un bloc et affecter une chambre. Utiliser **Chambres** pour créer une chambre et consulter son rattachement.

## Tester le scénario avec Postman

Utiliser `http://localhost:8080` et sélectionner **Basic Auth** dans l’onglet **Authorization**. Pour les requêtes avec un corps, sélectionner **Body → raw → JSON**.

| Méthode | Route | Exemple de corps ou résultat attendu |
|---|---|---|
| `GET` | `/api/chambres/status` | `200 OK` et port de l’instance Chambre |
| `POST` | `/api/blocs/add` | `{"nomBloc":"Bloc A","capaciteBloc":30}` |
| `POST` | `/api/chambres/add` | `{"numeroChambre":101,"typeChambre":"SIMPLE"}` |
| `POST` | `/api/chambres/add` | `{"numeroChambre":102,"typeChambre":"DOUBLE"}` |
| `GET` | `/api/chambres/get?idChambre=1` | Relever le `blocId` initial |
| `PUT` | `/api/blocs/affecter-chambre-bloc?idBloc=1` | Envoyer `[1,2]` et vérifier `204 No Content` |
| `GET` | `/api/chambres/get?idChambre=1` et `/api/chambres/get?idChambre=2` | Vérifier le nouveau `blocId` pour chaque chambre |

Remplacer les identifiants `1` et `2` par ceux retournés lors de la création. `idBloc` désigne le bloc cible. Le tableau JSON contient les identifiants des chambres, indépendamment de leur numéro.

Swagger UI est accessible directement sur [Bloc](http://localhost:8081/swagger-ui/index.html) et [Chambre](http://localhost:8082/swagger-ui/index.html).

## Scénario de panne

1. Choisir une chambre de test et relever son `blocId` avant la panne.
2. Arrêter toutes les instances de `chambre-service`.
3. Envoyer une nouvelle affectation via la Gateway et vérifier que la réponse indique `503 Service Unavailable`.
4. Redémarrer Chambre et vérifier son retour dans Eureka. Relire la chambre pour confirmer que son rattachement initial est toujours présent.
5. Si le circuit est ouvert, attendre qu’il autorise de nouveaux appels. Rejouer le `PUT`, vérifier `204`, puis relire la chambre pour confirmer la reprise.

Le projet utilise **Resilience4j** pour le circuit breaker, le Retry et le Rate Limiter. Lorsqu’une demande dépasse la limite de cinq affectations par seconde, elle reçoit `429 Too Many Requests`.

## Répartition de charge et observabilité

- **Load balancing** — lancer une deuxième instance de Chambre avec `SERVER_PORT=8083` et les mêmes paramètres MySQL. Répéter `GET /api/chambres/status` via la Gateway pour observer les réponses des instances sur `8082` et `8083`.
- **Prometheus et Grafana** — vérifier les cibles déclarées dans `monitoring/prometheus.yml`, puis visualiser les métriques JVM et HTTP dans Grafana.
- **Zipkin** — effectuer une affectation et rechercher la trace pour suivre la requête dans la Gateway, Bloc et Chambre.

## CQRS et Event Sourcing

La création CQRS est accessible directement sur `bloc-service` (`8081`). Envoyer un `POST /api/blocs/cqrs` avec un nom et une capacité, puis copier l’UUID retourné. Rechercher l’événement `BlocCreatedEvent` dans Axon Server et vérifier la projection MySQL `bloc_projection`. Consulter ensuite le bloc avec `GET /api/blocs/cqrs/{id}` en reprenant le même UUID.
