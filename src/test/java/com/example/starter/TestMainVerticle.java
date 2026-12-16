package com.example.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;

@ExtendWith(VertxExtension.class)
public class TestMainVerticle {

  @BeforeEach
  void deploy(Vertx vertx, VertxTestContext ctx) {
    vertx.deployVerticle(new MainVerticle())
        .onComplete(ctx.succeedingThenComplete());
  }

  @Test
  void create_then_list(Vertx vertx, VertxTestContext ctx) {
    WebClient client = WebClient.create(vertx);

    client.post(8888, "localhost", "/todos")
        .sendJsonObject(new JsonObject().put("title", "Test"))
        .compose(r -> {
          ctx.verify(() -> assertEquals(201, r.statusCode()));
          return client.get(8888, "localhost", "/todos").send();
        })
        .onComplete(ctx.succeeding(r -> {
          ctx.verify(() -> {
            assertEquals(200, r.statusCode());
            assertEquals(1, r.bodyAsJsonArray().size());
          });
          ctx.completeNow();
        }));
  }

  @Test
  void missing_title_returns_400(Vertx vertx, VertxTestContext ctx) {
    WebClient.create(vertx)
        .post(8888, "localhost", "/todos")
        .sendJsonObject(new JsonObject())
        .onComplete(ctx.succeeding(r -> {
          ctx.verify(() -> assertEquals(400, r.statusCode()));
          ctx.completeNow();
        }));
  }
}