# Task Manager (Vert.x + Vue.js + MongoDB)

Application full-stack de gestion de tâches, construite avec Java, Vert.x, Vue.js et MongoDB.

## Technologies

- **Backend** : Java 17, Vert.x 5, Vert.x Web, Vert.x MongoDB Client, Gradle
- **Frontend** : Vue.js 3, Pinia, Vite
- **Base de données** : MongoDB
- **Communication temps réel** : WebSocket + Vert.x Event Bus

## Architecture

```text
Vue.js + Pinia  ->  HTTP/JSON + WebSocket  ->  Vert.x  ->  MongoDB
  (port 5173)             (port 9000)                     (port 27017)
```

Le backend utilise les opérations asynchrones de Vert.x pour éviter de bloquer l'event loop. Les changements de tâches sont diffusés aux clients connectés via WebSocket.

## Prérequis

- JDK 17 ou plus
- Node.js 20 ou plus
- MongoDB en cours d'exécution

## Configuration

La configuration du backend est centralisée dans `AppConfig.java`. Les variables d'environnement sont prioritaires ; les valeurs indiquées ci-dessous sont utilisées par défaut pour faciliter le démarrage local.

| Variable | Description | Valeur par défaut |
|---|---|---|
| `PORT` | Port HTTP du backend | `9000` |
| `MONGO_URL` | URL de connexion MongoDB | `mongodb://localhost:27017` |
| `MONGO_DATABASE` | Nom de la base MongoDB | `todos_db` |
| `CORS_ORIGIN` | Origine autorisée du frontend | `http://localhost:5173` |
| `VITE_API_BASE_URL` | URL de base de l'API pour le frontend | `http://localhost:9000` |

### Backend

Copiez `.env.example` comme référence pour les variables nécessaires. Java ne charge pas automatiquement un fichier `.env` : définissez les variables dans votre terminal ou dans la configuration d'exécution de votre IDE.

Exemple PowerShell (Windows) :

```powershell
$env:PORT="9000"
$env:MONGO_URL="mongodb://localhost:27017"
$env:MONGO_DATABASE="todos_db"
$env:CORS_ORIGIN="http://localhost:5173"
```

Exemple Bash (Linux/macOS) :

```bash
export PORT=9000
export MONGO_URL=mongodb://localhost:27017
export MONGO_DATABASE=todos_db
export CORS_ORIGIN=http://localhost:5173
```

### Frontend

Le frontend utilise Vite. Pour personnaliser l'URL de l'API, copiez `frontend/.env.example` vers `frontend/.env` puis modifiez `VITE_API_BASE_URL`. Vite charge automatiquement ce fichier au démarrage.

Les variables préfixées par `VITE_` sont intégrées au code client et visibles dans le navigateur : n'y placez jamais de mot de passe, jeton ou autre secret.

## Installation et démarrage

1. Démarrez MongoDB.
2. Démarrez le backend depuis la racine du projet :

   Windows :
   ```powershell
   .\gradlew.bat run
   ```

   Linux/macOS :
   ```bash
   ./gradlew run
   ```

3. Dans un autre terminal, installez et démarrez le frontend :

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

4. Ouvrez http://localhost:5173.

## API REST

| Méthode | Route | Description |
|---|---|---|
| GET | `/todos` | Liste des tâches (`?done=true` pour filtrer) |
| GET | `/todos/:id` | Détail d'une tâche |
| POST | `/todos` | Créer une tâche (`{"title":"..."}`) |
| PUT | `/todos/:id/done` | Marquer comme terminée |
| DELETE | `/todos/:id` | Supprimer une tâche |

Codes d'erreur : `400` (données invalides), `404` (tâche introuvable), `500` (erreur serveur).

## Structure utile

- `src/main/java/com/example/starter/AppConfig.java` : configuration centralisée du backend.
- `src/main/java/com/example/starter/MainVerticle.java` : serveur HTTP, routes REST, MongoDB et WebSocket.
- `frontend/src/stores/todos.js` : état Pinia, appels API et connexion WebSocket.
- `.env.example` : exemple de variables du backend.
- `frontend/.env.example` : exemple de configuration du frontend.
