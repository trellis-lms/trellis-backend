package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.fail;

import io.trellis.assessment.api.live.LiveProtocol;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import lombok.val;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** A browser's side of the live connection: what arrived, in order, and how it was closed. */
final class LiveClient implements WebSocket.Listener, AutoCloseable {
  static final String ORIGIN = "http://localhost:3000";
  private static final Duration PATIENCE = Duration.ofSeconds(10);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final LinkedBlockingQueue<JsonNode> inbox = new LinkedBlockingQueue<>();
  private final CompletableFuture<Integer> closed = new CompletableFuture<>();
  private final List<String> frames = new ArrayList<>();
  private final StringBuilder partial = new StringBuilder();
  private final HttpClient http = HttpClient.newHttpClient();
  private WebSocket socket;

  static LiveClient connect(
      final int port, final String challengeId, final String ticket, final String origin)
      throws Exception {
    val client = new LiveClient();
    val builder = client.http.newWebSocketBuilder();
    if (origin != null) {
      builder.header("Origin", origin);
    }
    try {
      client.socket =
          builder
              .subprotocols(LiveProtocol.SUBPROTOCOL, ticket)
              .buildAsync(
                  URI.create("ws://localhost:" + port + LiveProtocol.PATH + challengeId), client)
              .get(PATIENCE.toSeconds(), TimeUnit.SECONDS);
    } catch (final Exception refused) {
      client.http.shutdownNow();
      throw refused;
    }
    return client;
  }

  String subprotocol() {
    return socket.getSubprotocol();
  }

  void send(final String type, final Map<String, Object> data) throws Exception {
    socket
        .sendText(JSON.writeValueAsString(Map.of("type", type, "data", data)), true)
        .get(PATIENCE.toSeconds(), TimeUnit.SECONDS);
  }

  /** The data of the next message of the type, skipping others. */
  JsonNode await(final String type) throws Exception {
    return await(type, data -> true);
  }

  JsonNode await(final String type, final Predicate<JsonNode> wanted) throws Exception {
    val seen = new ArrayList<String>();
    val deadline = System.nanoTime() + PATIENCE.toNanos();
    while (System.nanoTime() < deadline) {
      val message = inbox.poll(100, TimeUnit.MILLISECONDS);
      if (message == null) {
        continue;
      }
      seen.add(message.path("type").asString());
      if (type.equals(message.path("type").asString()) && wanted.test(message.path("data"))) {
        return message.path("data");
      }
    }
    val end = closed.isDone() ? "; the connection closed with " + closed.join() : "";
    return fail("No " + type + " arrived; saw " + seen + end);
  }

  int closeCode() throws Exception {
    return closed.get(PATIENCE.toSeconds(), TimeUnit.SECONDS);
  }

  boolean isClosed() {
    return closed.isDone();
  }

  /** Every frame received so far, as text. */
  synchronized String transcript() {
    return String.join("\n", frames);
  }

  @Override
  public CompletionStage<?> onText(
      final WebSocket webSocket, final CharSequence data, final boolean last) {
    partial.append(data);
    if (last) {
      val frame = partial.toString();
      partial.setLength(0);
      synchronized (this) {
        frames.add(frame);
      }
      inbox.add(JSON.readTree(frame));
    }
    webSocket.request(1);
    return null;
  }

  @Override
  public CompletionStage<?> onClose(
      final WebSocket webSocket, final int statusCode, final String reason) {
    closed.complete(statusCode);
    return null;
  }

  @Override
  public void onError(final WebSocket webSocket, final Throwable error) {
    closed.complete(-1);
  }

  @Override
  public void close() {
    if (socket != null) {
      socket.abort();
    }
    http.shutdownNow();
  }
}
