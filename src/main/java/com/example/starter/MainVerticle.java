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
    router.route().handler(Bo