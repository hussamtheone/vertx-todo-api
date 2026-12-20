package com.example.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

  private MainVerticle verticle;

  @BeforeEach
  void deploy(Vertx vertx, VertxTestContext ctx) {
    verticle = new MainVerticle(0);

    vertx.deployVerticle(verticle)
        .onComplete(ctx.succeedingThenComplete());
  }

  @Test
  void create_then_list(Vertx vertx, VertxTestContext ctx) {
    WebClient client = WebClient.create(vertx);
    int port = verticle.port();
    String title = "Test-" + java.util.UUID.randomUUID();

    client.post(port, "localhost", "/todos")
        .sendJsonObject(new JsonObject().put("title", title))
        .compose(r -> {
          ctx.verify(() -> assertEquals(201, r.statusCode()));
          return client.get(port, "localhost", "/todos").send();
        })
        .onComplete(ctx.succeeding(r -> {
          ctx.verify(() -> {
            assertEquals(200, r.statusCode());

            boolean found = r.bodyAsJsonArray().stream()
                .anyMatch(item -> title.equals(
                    ((JsonObject) item).getString("title")));

            assertTrue(found, "Created task should exist in the list");
          });
          ctx.completeNow();
        }));
  }

  @Test
  void missing_title_returns_400(Vertx vertx, VertxTestContext ctx) {
    int port = verticle.port();

    WebClient.create(vertx)
        .post(port, "localhost", "/todos")
        .sendJsonObject(new JsonObject())
        .onComplete(ctx.succeeding(r -> {
          ctx.verify(() -> assertEquals(400, r.statusCode()));
          ctx.completeNow();
        }));
  }

  @Test
  void get_todo_by_id(Vertx vertx, VertxTestContext ctx) {
    WebClient client = WebClient.create(vertx);
    int port = verticle.port();
    String title = "Get-Test-" + java.util.UUID.randomUUID();

    client.post(port, "localhost", "/todos")
        .sendJsonObject(new JsonObject().put("title", title))
        .compose(response -> {
          ctx.verify(() -> assertEquals(201, response.statusCode()));

          String id = response.bodyAsJsonObject().getString("id");

          return client.get(port, "localhost", "/todos/" + id).send();
        })
        .onComplete(ctx.succeeding(response -> {
          ctx.verify(() -> {
            assertEquals(200, response.statusCode());
            assertEquals(title,
                response.bodyAsJsonObject().getString("title"));
          });
          ctx.completeNow();
        }));
  }

  @Test
  void delete_todo_by_id(Vertx vertx, VertxTestContext ctx) {
    WebClient client = WebClient.create(vertx);
    int port = verticle.port();
    String title = "Delete-Test-" + java.util.UUID.randomUUID();

    client.post(port, "localhost", "/todos")
        .sendJsonObject(new JsonObject().put("title", title))
        .compose(response -> {
          ctx.verify(() -> assertEquals(201, response.statusCode()));

          String id = response.bodyAsJsonObject().getString("id");

          return client.delete(port, "localhost", "/todos/" + id).send()
              .compose(deleteResponse -> {
                ctx.verify(() -> assertEquals(204, deleteResponse.statusCode()));
                return client.get(port, "localhost", "/todos/" + id).send();
              });
        })
        .onComplete(ctx.succeeding(response -> {
          ctx.verify(() -> assertEquals(404, response.statusCode()));
          ctx.completeNow();
        }));
  }

  @Test
  void complete_todo_by_id(Vertx vertx, VertxTestContext ctx) {
    WebClient client = WebClient.create(vertx);
    int port = verticle.port();
    String title = "Complete-Test-" + java.util.UUID.randomUUID();

    client.post(port, "localhost", "/todos")
        .sendJsonObject(new JsonObject().put("title", title))
        .compose(response -> {
          ctx.verify(() -> assertEquals(201, response.statusCode()));

          String id = response.bodyAsJsonObject().getString("id");

          return client.put(port, "localhost", "/todos/" + id + "/done")
              .send();
        })
        .onComplete(ctx.succeeding(response -> {
          ctx.verify(() -> {
            assertEquals(200, response.statusCode());
            assertTrue(response.bodyAsJsonObject().getBoolean("done"));
          });
          ctx.completeNow();
        }));
  }
}