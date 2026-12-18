package com.example.starter;

import java.time.Instant;

import io.vertx.core.Future;
import io.vertx.core.VerticleBase;
import io.vertx.core.eventbus.MessageConsumer;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.ServerWebSocket;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.mongo.FindOptions;
import io.vertx.ext.mongo.MongoClient;
import io.vertx.ext.mongo.UpdateOptions;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.ext.web.handler.CorsHandler;

// Un Verticle est l'unité de code déployée par Vert.x
public class MainVerticle extends VerticleBase {

  private static final String COLLECTION = "todos";
  // Adresse de l'Event Bus sur laquelle on publie chaque changement
  private static final String CHANGES_ADDRESS = "todos.changed";

  private final int port;
  private volatile int actualPort;
  private MongoClient mongo;

  public MainVerticle() {
    this(AppConfig.PORT);
  }

  public MainVerticle(int port) {
    this.port = port;
  }

  public int port() {
    return actualPort;
  }

  // Appelée au démarrage : on prépare Mongo, les routes et le serveur
  @Override
  public Future<?> start() {
    // 1. Connexion à MongoDB (client asynchrone, non bloquant)
    JsonObject config = new JsonObject()
        .put("connection_string", AppConfig.MONGO_URL)
        .put("db_name", AppConfig.MONGO_DATABASE)
        .put("useObjectId", true);
    mongo = MongoClient.createShared(vertx, config);

    Router router = Router.router(vertx);

    // 2. CORS : autorise l'origine du frontend configurée dans l'environnement
    router.route().handler(CorsHandler.create()
        .addOrigin(AppConfig.CORS_ORIGIN)
        .allowedMethod(HttpMethod.GET)
        .allowedMethod(HttpMethod.POST)
        .allowedMethod(HttpMethod.PUT)
        .allowedMethod(HttpMethod.DELETE)
        .allowedHeader("Content-Type"));

    // 3. BodyHandler : permet de lire le JSON du corps des requêtes
    router.route().handler(BodyHandler.create());

    // 4. Routes de l'API REST
    router.get("/todos").handler(this::list);
    router.get("/todos/:id").handler(this::getOne);
    router.post("/todos").handler(this::create);
    router.put("/todos/:id/done").handler(this::markDone);
    router.delete("/todos/:id").handler(this::delete);

    // 5. Serveur HTTP + WebSocket sur le même port
    return vertx.createHttpServer()
        .webSocketHandler(this::onWebSocket)
        .requestHandler(router)
        .listen(port)
        .onSuccess(s -> {
          actualPort = s.actualPort();
          System.out.println("Serveur demarre sur le port " + actualPort);
        });
  }

  // Un client se connecte en WebSocket sur /ws
  private void onWebSocket(ServerWebSocket ws) {
    if (!"/ws".equals(ws.path())) {
      ws.close();
      return;
    }
    // Chaque message publié sur l'Event Bus est renvoyé à ce client
    MessageConsumer<String> consumer = vertx.eventBus()
        .consumer(CHANGES_ADDRESS, msg -> ws.writeTextMessage(msg.body()));
    // Quand le client part, on arrête d'écouter
    ws.closeHandler(v -> consumer.unregister());
    ws.exceptionHandler(err -> consumer.unregister());
  }

  // Diffuse un événement à tous les clients connectés (via l'Event Bus)
  private void publishChange(String type) {
    vertx.eventBus().publish(
        CHANGES_ADDRESS,
        new JsonObject().put("type", type).encode());
  }

  // GET /todos : liste des tâches (filtre optionnel ?done=true)
  private void list(RoutingContext ctx) {
    String done = ctx.request().getParam("done");
    JsonObject query = new JsonObject();
    if (done != null) {
      query.put("done", Boolean.parseBoolean(done));
    }
    // Appel asynchrone : onSuccess s'exécute quand Mongo répond
    mongo.find(COLLECTION, query)
        .onSuccess(docs -> {
          JsonArray result = new JsonArray();
          docs.forEach(d -> result.add(toDto(d)));
          ctx.json(result);
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  // GET /todos/:id : une seule tâche
  private void getOne(RoutingContext ctx) {
    JsonObject query = byId(ctx);
    if (query == null) return;
    mongo.findOne(COLLECTION, query, null)
        .onSuccess(doc -> {
          if (doc == null) {
            error(ctx, 404, "Tache introuvable");
          } else {
            ctx.json(toDto(doc));
          }
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  // POST /todos : créer une tâche
  private void create(RoutingContext ctx) {
    // 1. Lire le JSON reçu
    JsonObject body;
    try {
      body = ctx.body().asJsonObject();
    } catch (Exception e) {
      body = null;
    }
    // 2. Valider le titre
    String title = body == null ? null : body.getString("title");
    if (title == null || title.isBlank()) {
      error(ctx, 400, "Le titre est obligatoire");
      return;
    }
    // 3. Construire le document
    JsonObject doc = new JsonObject()
        .put("title", title.trim())
        .put("done", false)
        .put("createdAt", Instant.now().toString());

    // 4. Sauvegarder, répondre 201, puis prévenir les autres clients
    mongo.save(COLLECTION, doc)
        .onSuccess(id -> {
          doc.put("_id", id);
          ctx.response().setStatusCode(201);
          ctx.json(toDto(doc));
          publishChange("created");
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  // PUT /todos/:id/done : marquer une tâche comme terminée
  private void markDone(RoutingContext ctx) {
    JsonObject query = byId(ctx);
    if (query == null) return;
    // $set modifie uniquement le champ "done"
    JsonObject update = new JsonObject()
        .put("$set", new JsonObject().put("done", true));

    // Met à jour et renvoie le document modifié
    mongo.findOneAndUpdateWithOptions(
            COLLECTION, query, update,
            new FindOptions(),
            new UpdateOptions().setReturningNewDocument(true))
        .onSuccess(doc -> {
          if (doc == null) {
            error(ctx, 404, "Tache introuvable");
          } else {
            ctx.json(toDto(doc));
            publishChange("updated");
          }
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  // DELETE /todos/:id : supprimer une tâche
  private void delete(RoutingContext ctx) {
    JsonObject query = byId(ctx);
    if (query == null) return;
    mongo.removeDocument(COLLECTION, query)
        .onSuccess(result -> {
          if (result.getRemovedCount() == 0) {
            error(ctx, 404, "Tache introuvable");
          } else {
            ctx.response().setStatusCode(204).end();
            publishChange("deleted");
          }
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  // Vérifie l'id (24 caractères hexadécimaux) et prépare la requête Mongo
  private JsonObject byId(RoutingContext ctx) {
    String id = ctx.pathParam("id");
    if (id == null || !id.matches("[0-9a-fA-F]{24}")) {
      error(ctx, 400, "Identifiant invalide");
      return null;
    }
    return new JsonObject().put("_id", id);
  }

  // Convertit un document Mongo ("_id") en objet API ("id" en texte)
  private JsonObject toDto(JsonObject doc) {
    JsonObject dto = doc.copy();
    Object id = dto.getValue("_id");
    dto.remove("_id");
    if (id instanceof JsonObject) {
      id = ((JsonObject) id).getString("$oid");
    }
    dto.put("id", id);
    return dto;
  }

  // Réponse d'erreur au format JSON : {"error": "..."}
  private void error(RoutingContext ctx, int status, String msg) {
    ctx.response()
        .setStatusCode(status)
        .putHeader("Content-Type", "application/json; charset=utf-8")
        .end(new JsonObject().put("error", msg).encode());
  }
}
