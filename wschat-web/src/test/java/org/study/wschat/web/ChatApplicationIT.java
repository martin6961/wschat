package org.study.wschat.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.MessageHandler;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ChatApplicationIT {

  private static final HttpClient HTTP = HttpClient.newHttpClient();
  private static final String DB_URL = "jdbc:h2:mem:wschat-it;DB_CLOSE_DELAY=-1";

  private static Tomcat tomcat;
  private static Path baseDir;
  private static String baseUrl;

  @BeforeAll
  static void startServer() throws Exception {
    System.setProperty("wschat.db.url", DB_URL);
    System.setProperty("wschat.chat.default-limit", "5");
    System.setProperty("wschat.chat.max-limit", "10");

    Path war = Path.of("target", "wschat.war").toAbsolutePath();
    assertThat(war).as("Failsafe runs after package; the WAR must exist").exists();

    baseDir = Files.createTempDirectory("wschat-it-");
    Path appBase = Files.createDirectories(baseDir.resolve("webapps"));

    tomcat = new Tomcat();
    tomcat.setBaseDir(baseDir.toString());
    tomcat.setPort(0);
    tomcat.getHost().setAppBase(appBase.toString());
    tomcat.getHost().setAutoDeploy(false);
    tomcat.getConnector();
    tomcat.addWebapp("/wschat", war.toString());
    tomcat.start();

    baseUrl = "http://localhost:" + tomcat.getConnector().getLocalPort() + "/wschat";
    awaitHealth();
  }

  @AfterAll
  static void stopServer() throws Exception {
    if (tomcat != null) {
      tomcat.stop();
      tomcat.destroy();
    }
    if (baseDir != null) {
      deleteRecursively(baseDir);
    }
    System.clearProperty("wschat.db.url");
    System.clearProperty("wschat.chat.default-limit");
    System.clearProperty("wschat.chat.max-limit");
  }

  @Test
  void healthIsUp() throws Exception {
    HttpResponse<String> response = send(get("/health"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("\"status\":\"UP\"");
  }

  @Test
  void postThenGetReturnsSavedMessage() throws Exception {
    String room = room("http");
    String text = "hello-" + UUID.randomUUID();

    HttpResponse<String> post = send(post("/api/messages", json(room, "alice", text)));
    assertThat(post.statusCode()).isEqualTo(201);
    assertThat(post.body()).contains("\"room\":\"" + room + "\"").contains(text);

    HttpResponse<String> get = send(get("/api/messages?room=" + room + "&limit=10"));
    assertThat(get.statusCode()).isEqualTo(200);
    assertThat(get.body()).contains(text);
  }

  @Test
  void rejectsLimitAboveConfiguredMax() throws Exception {
    HttpResponse<String> response = send(get("/api/messages?room=" + room("limit") + "&limit=11"));

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("\"error\"");
  }

  @Test
  void rejectsInvalidRoom() throws Exception {
    HttpResponse<String> response = send(get("/api/messages?room=BAD"));

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("\"error\"");
  }

  @Test
  void rejectsNonJsonContentType() throws Exception {
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(baseUrl + "/api/messages"))
            .header("Content-Type", "text/plain")
            .POST(HttpRequest.BodyPublishers.ofString(json(room("type"), "alice", "hello")))
            .build();

    HttpResponse<String> response = send(request);

    assertThat(response.statusCode()).isEqualTo(415);
  }

  @Test
  void websocketBroadcastsSavedMessage() throws Exception {
    String room = room("ws");
    BlockingQueue<String> received = new LinkedBlockingQueue<>();

    WebSocketContainer container = ContainerProvider.getWebSocketContainer();
    Endpoint endpoint =
        new Endpoint() {
          @Override
          public void onOpen(Session session, EndpointConfig config) {
            session.addMessageHandler(
                new MessageHandler.Whole<String>() {
                  @Override
                  public void onMessage(String message) {
                    received.add(message);
                  }
                });
          }
        };

    Session session = null;
    try {
      session =
          container.connectToServer(
              endpoint,
              ClientEndpointConfig.Builder.create().build(),
              URI.create("ws://localhost:" + tomcat.getConnector().getLocalPort()
                  + "/wschat/ws/chat/" + room));
      session
          .getBasicRemote()
          .sendText("{\"author\":\"bob\",\"text\":\"live\"}");

      String message = received.poll(5, TimeUnit.SECONDS);
      assertThat(message)
          .as("WebSocket broadcast")
          .isNotNull()
          .contains("\"room\":\"" + room + "\"")
          .contains("\"author\":\"bob\"")
          .contains("\"text\":\"live\"");
    } finally {
      if (session != null) {
        session.close();
      }
    }
  }

  private static HttpRequest get(String path) {
    return HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
  }

  private static HttpRequest post(String path, String body) {
    return HttpRequest.newBuilder(URI.create(baseUrl + path))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();
  }

  private static HttpResponse<String> send(HttpRequest request)
      throws IOException, InterruptedException {
    return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private static String json(String room, String author, String text) {
    return "{\"room\":\"%s\",\"author\":\"%s\",\"text\":\"%s\"}"
        .formatted(room, author, text);
  }

  private static String room(String prefix) {
    return prefix + "-" + UUID.randomUUID().toString().substring(0, 12);
  }

  private static void awaitHealth() throws Exception {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    while (System.nanoTime() < deadline) {
      try {
        if (send(get("/health")).statusCode() == 200) {
          return;
        }
      } catch (IOException ignored) {
      }
      Thread.sleep(100);
    }
    throw new IllegalStateException("wschat did not become healthy");
  }

  private static void deleteRecursively(Path root) throws IOException {
    try (Stream<Path> paths = Files.walk(root)) {
      paths
          .sorted(Comparator.reverseOrder())
          .forEach(
              path -> {
                try {
                  Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
              });
    }
  }
}
