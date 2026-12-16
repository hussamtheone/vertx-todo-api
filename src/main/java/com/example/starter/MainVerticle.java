package com.example.starter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import io.vertx.core.Future;
import io.vertx.core.VerticleBase;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;

public class MainVerticle extends VerticleBase {

  private final Map<Integer, JsonObject> todos = new LinkedHashMap<>();
  private final AtomicInteger seq = new AtomicInteger();

  private final int port;
  private volatile int actualPort;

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
    Router router = Router.router(vertx);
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
          System.out.println("Server f port " + actualPort);
        });
  }

  private void list(RoutingContext ctx) {
    String done = ctx.request().getParam("done"); // ?done=true
    JsonArray result = new JsonArray();
    for (JsonObject t : todos.values()) {
      if (done == null || t.getBoolean("done") == Boolean.parseBoolean(done)) {
        result.add(t);
      }
    }
    ctx.json(result);
  }

  private void getOne(RoutingContext ctx) {
    JsonObject todo = find(ctx);
    if (todo != null) ctx.json(todo);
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
      error(ctx, 400, "title obligatoire");
      return;
    }
    int id = seq.incrementAndGet();
    JsonObject todo = new JsonObject()
        .put("id", id).put("title", title.trim()).put("done", false);
    todos.put(id, todo);
    ctx.response().setStatusCode(201);
    ctx.json(todo);
  }

  private void markDone(RoutingContext ctx) {
    JsonObject todo = find(ctx);
    if (todo != null) {
      todo.put("done", true);
      ctx.json(todo);
    }
  }

  private void delete(RoutingContext ctx) {
    JsonObject todo = find(ctx);
    if (todo != null) {
      todos.remove(todo.getInteger("id"));
      ctx.response().setStatusCode(204).end();
    }
  }

  // Kay3ti l todo, wla kaysift 400/404 w kayrja3 null
  private JsonObject find(RoutingContext ctx) {
    int id;
    try {
      id = Integer.parseInt(ctx.pathParam("id"));
    } catch (NumberFormatException e) {
      error(ctx, 400, "id khass ykon raqm");
      return null;
    }
    JsonObject todo = todos.get(id);
    if (todo == null) error(ctx, 404, "todo ma kaynach");
    return todo;
  }

  private void error(RoutingContext ctx, int status, String msg) {
    ctx.response()
        .setStatusCode(status)
        .putHeader("Content-Type", "application/json")
        .end(new JsonObject().put("error", msg).encode());
  }
}