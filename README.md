# Task Manager (Vert.x + Vue.js + MongoDB)

Application full-stack de gestion de tâches.

## Technologies

- **Backend** : Java, Vert.x (Vert.x Web, Vert.x MongoDB Client), Gradle
- **Frontend** : Vue.js 3, Pinia, Vite
- **Base de données** : MongoDB

## Architecture

```
Vue.js + Pinia  ->  HTTP/JSON  ->  Vert.x (Router + Verticle)  ->  MongoDB
  (port 5173)                          (port 9000)               (port 27017)
```

Le backend est réactif et non bloquant : chaque requête est traitée par l'event loop de Vert.x, et les accès à MongoDB sont asynchrones (`Future`).

## Prérequis

- JDK 17 ou plus
- Node.js 20 ou plus
- MongoDB en cours d'exécution sur `localhost:27017`

## Lancer le projet

Backend :

```
./gradlew run
```

Frontend (dans un autre terminal) :

```
cd frontend
npm install
npm run dev
```

Ouvrir ensuite http://localhost:5173

## API REST

| Méthode | Route | Description |
|---|---|---|
| GET | `/todos` | Liste des tâches (`?done=true` pour filtrer) |
| GET | `/todos/:id` | Détail d'une tâche |
| POST | `/todos` | Créer une tâche (`{"title": "..."}`) |
| PUT | `/todos/:id/done` | Marquer comme terminée |
| DELETE | `/todos/:id` | Supprimer une tâche |

Codes d'erreur : `400` (données invalides), `404` (tâche introuvable), `500` (erreur serveur).