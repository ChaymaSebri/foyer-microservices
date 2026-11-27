# Frontend Foyer

Copie le dossier `frontend/` à la racine de ton projet, à côté de `api-gateway/`, `bloc-service/` et `chambre-service/`.

## Démarrage

Démarre la Gateway et les services du projet. Avec Node.js 20 ou plus récent, ouvre un terminal dans le dossier frontend et lance :

```powershell
npm start
```

Ouvre http://127.0.0.1:3000. Aucune dépendance npm à installer. Utilise les identifiants Basic Auth configurés dans `GATEWAY_USER` et `GATEWAY_PASSWORD`. Le navigateur appelle le serveur frontend, qui transmet les requêtes à la Gateway. Cette organisation fonctionne sans ajouter de règle CORS côté Spring.

Si les ports de ton projet diffèrent, définis ces variables avant le démarrage :

```powershell
$env:FRONTEND_PORT = '3002'
$env:GATEWAY_URL = 'http://localhost:8080'
npm start
```

Le serveur frontend écoute sur l’interface locale. Les identifiants saisis sont utilisés pour les requêtes et l’application ne les enregistre pas.

## Démonstration

1. Ouvre **Connexion Gateway**, saisis tes identifiants et clique sur **Tester la connexion**. Le port de l’instance Chambre s’affiche lorsque l’API le renvoie.
2. Dans **Blocs**, crée un bloc. La fiche affiche son identifiant, son nom et sa capacité si l’API renvoie l’identifiant.
3. Dans **Chambres**, crée une chambre, puis consulte sa fiche pour voir son rattachement initial.
4. Dans **Blocs**, affecte la chambre au bloc. Les champs se remplissent à partir des identifiants renvoyés à la création. Après confirmation, **Voir la fiche de la chambre** ouvre la fiche actualisée.

| Action | Requête Gateway |
|---|---|
| Tester la connexion | GET /api/chambres/status |
| Créer un bloc | POST /api/blocs/add |
| Créer une chambre | POST /api/chambres/add |
| Consulter une chambre | GET /api/chambres/get?idChambre=… |
| Affecter une chambre | PUT /api/blocs/affecter-chambre-bloc?idBloc=… avec un tableau d’identifiants de chambres |

Le type SIMPLE est documenté dans le README du projet. Vérifie DOUBLE et TRIPLE dans le Swagger de ton service Chambre si ton énumération a été personnalisée.

