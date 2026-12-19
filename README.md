# Task Manager

Full-stack task management application built with **Java 17, Vert.x 5, Vue.js 3 and MongoDB**.

The application allows users to create, retrieve, complete and delete tasks. It also supports real-time updates through WebSockets.

## Table of Contents

- [Overview](#overview)
- [Technologies](#technologies)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Configuration](#configuration)
- [Installation](#installation)
- [API Endpoints](#api-endpoints)

## Overview

Task Manager is a full-stack application composed of:

- A REST API developed with Vert.x.
- A Vue.js frontend.
- A MongoDB database.
- Real-time communication using WebSockets and Vert.x Event Bus.

## Technologies

| Component | Technologies |
|---|---|
| Backend | Java 17, Vert.x 5, Gradle |
| Frontend | Vue.js 3, Pinia, Vite |
| Database | MongoDB |
| Communication | REST API, WebSocket |
| Build Tool | Gradle |

## Architecture

```text
       FRONTEND
       Vue.js 3
       Pinia + Vite
           |
           | HTTP / JSON
           | WebSocket
           |
           v
       BACKEND
       Java 17
       Vert.x 5
           |
           v
       DATABASE
       MongoDB
```

### Default Ports

- Frontend: `5173`
- Backend: `9000`
- MongoDB: `27017`

## Project Structure

```text
vertx-todo-api/
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── assets/
│   │   ├── components/
│   │   └── stores/
│   ├── .env.example
│   └── package.json
│
├── src/
│   └── main/
│       └── java/
│           └── com/example/starter/
│               ├── AppConfig.java
│               └── MainVerticle.java
│
├── gradle/
│   └── wrapper/
│
├── .env.example
├── .gitignore
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
└── gradlew.bat
```

## Prerequisites

Before running the application, install:

- Java JDK 17 or later.
- Node.js 20 or later.
- npm.
- MongoDB.
- Git.

## Configuration

The backend configuration is managed through environment variables.

| Variable | Default Value |
|---|---|
| `PORT` | `9000` |
| `MONGO_URL` | `mongodb://localhost:27017` |
| `MONGO_DATABASE` | `todos_db` |
| `CORS_ORIGIN` | `http://localhost:5173` |


### Backend Configuration

Example using Windows PowerShell:

```powershell
$env:PORT="9000"
$env:MONGO_URL="mongodb://localhost:27017"
$env:MONGO_DATABASE="todos_db"
$env:CORS_ORIGIN="http://localhost:5173"
```Java does not load `.env` files automatically. Backend environment variables must be configured in the terminal or IDE run configuration before starting the application.

### Frontend Configuration

Create a `.env` file inside the `frontend` directory using `.env.example` as a reference.

```env
VITE_API_BASE_URL=http://localhost:9000
```

### 1. Clone the repository

```bash
git clone https://github.com/hussamtheone/vertx-todo-api.git
cd vertx-todo-api
```

### 2. Start MongoDB

Make sure MongoDB is running locally.

### 3. Start the Backend

From the project root:

Windows:

```powershell
.\gradlew.bat run
```

Linux/macOS:

```bash
./gradlew run
```

### 4. Start the Frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

### 5. Access the Application

Frontend:

http://localhost:5173

Backend:

http://localhost:9000

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/todos` | Retrieve all tasks |
| GET | `/todos/:id` | Retrieve a task |
| POST | `/todos` | Create a task |
| PUT | `/todos/:id/done` | Mark a task as completed |
| DELETE | `/todos/:id` | Delete a task |

### Example: Create a Task

Request:

```json
{
  "title": "Learn Vert.x"
}
```

Endpoint:

```http
POST /todos
```

## Error Handling

| Status Code | Description |
|---|---|
| 400 | Invalid request |
| 404 | Task not found |
| 500 | Internal server error |

## Environment Variables and Security

- Never commit `.env` files containing private configuration.
- Use `.env.example` to document required variables.
- Never expose database credentials or private tokens in frontend environment variables.

## Author

**Hossam Hasnaoui**

GitHub: https://github.com/hussamtheone

---

Built with Java, Vert.x, Vue.js and MongoDB.
