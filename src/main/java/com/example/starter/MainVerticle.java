package com.example.starter;

import java.time.Instant;

import io.vertx.core.Future;
import io.vertx.core.VerticleBase;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.mongo.FindOptions;
import io.vertx.ext.mongo.MongoClient;
import io.vertx.ext.mongo.UpdateOptions;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.ext.web.handler.CorsHandler;

public class MainVerticle extends VerticleBase {

  private static final String COLLECTION = "todos";

  private final int port;
  private volatile int actualPort;
  private MongoClient mongo;

  public MainVerticle() {
    this(9000);
  }

  public MainVerticle(int port) {
    this.port = port;
  }

  public int port() {
    return actualPort;
  }

  @Override
  public Future<?> start() {
    JsonObject config = new JsonObject()
        .put("connection_string", "mongodb://localhost:27017")
        .put("db_name", "todos_db")
        .put("useObjectId", true);
    mongo = MongoClient.createShared(vertx, config);

    Router router = Router.router(vertx);

    router.route().handler(CorsHandler.create()
        .addOrigin("http://localhost:5173")
        .allowedMethod(HttpMethod.GET)
        .allowedMethod(HttpMethod.POST)
        .allowedMethod(HttpMethod.PUT)
        .allowedMethod(HttpMethod.DELETE)
        .allowedHeader("Content-Type"));
    router.route().handler(BodyHandler.create());

    router.get("/todos").handler(this::list);
    router.get("/todos/:id").handler(this::getOne);
    router.post("/todos").handler(this::create);
    router.put("/todos/:id/done").handler(this::markDone);
    router.delete("/todos/:id").handler(this::delete);

    return vertx.createHttpServer()
        .requestHandler(router)
        .listen(port)
        .onSuccess(s -> {
          actualPort = s.actualPort();
          System.out.println("Serveur demarre sur le port " + actualPort);
        });
  }

  private void list(RoutingContext ctx) {
    String done = ctx.request().getParam("done");
    JsonObject query = new JsonObject();
    if (done != null) {
      query.put("done", Boolean.parseBoolean(done));
    }
    mongo.find(COLLECTION, query)
        .onSuccess(docs -> {
          JsonArray result = new JsonArray();
          docs.forEach(d -> result.add(toDto(d)));
          ctx.json(result);
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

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

  private void create(RoutingContext ctx) {
    JsonObject body;
    try {
      body = ctx.body().asJsonObject();
    } catch (Exception e) {
      body = null;
    }
    String title = body == null ? null : body.getString("title");
    if (title == null || title.isBlank()) {
      error(ctx, 400, "Le titre est obligatoire");
      return;
    }
    JsonObject doc = new JsonObject()
        .put("title", title.trim())
        .put("done", false)
        .put("createdAt", Instant.now().toString());

    mongo.save(COLLECTION, doc)
        .onSuccess(id -> {
          doc.put("_id", id);
          ctx.response().setStatusCode(201);
          ctx.json(toDto(doc));
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  private void markDone(RoutingContext ctx) {
    JsonObject query = byId(ctx);
    if (query == null) return;
    JsonObject update = new JsonObject()
        .put("$set", new JsonObject().put("done", true));

    mongo.findOneAndUpdateWithOptions(
            COLLECTION, query, update,
            new FindOptions(),
            new UpdateOptions().setReturningNewDocument(true))
        .onSuccess(doc -> {
          if (doc == null) {
            error(ctx, 404, "Tache introuvable");
          } else {
            ctx.json(toDto(doc));
          }
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  private void delete(RoutingContext ctx) {
    JsonObject query = byId(ctx);
    if (query == null) return;
    mongo.removeDocument(COLLECTION, query)
        .onSuccess(result -> {
          if (result.getRemovedCount() == 0) {
            error(ctx, 404, "Tache introuvable");
          } else {
            ctx.response().setStatusCode(204).end();
          }
        })
        .onFailure(err -> error(ctx, 500, "Erreur serveur"));
  }

  private JsonObject byId(RoutingContext ctx) {
    String id = ctx.pathParam("id");
    if (id == null || !id.matches("[0-9a-fA-F]{24}")) {
      error(ctx, 400, "Identifiant invalide");
      return null;
    }
    return new JsonObject().put("_id", id);
  }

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

  private void error(RoutingContext ctx, int status, String msg) {
    ctx.response()
        .setStatusCode(status)
        .putHeader("Content-Type", "application/json; charset=utf-8")
        .end(new JsonObject().put("error", msg).encode());
  }
}