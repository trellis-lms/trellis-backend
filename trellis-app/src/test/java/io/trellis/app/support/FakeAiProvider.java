package io.trellis.app.support;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.val;

/** Stands in for the three AI providers when "Test" calls them: one answer, every call recorded. */
public final class FakeAiProvider implements AutoCloseable {
  private final HttpServer server;
  private final List<Call> calls = new CopyOnWriteArrayList<>();
  private final List<String> requests = new CopyOnWriteArrayList<>();
  private volatile int status = 200;
  private volatile String body = "{}";
  private volatile long delayMs;

  public record Call(String path, String geminiKey, String anthropicKey, String authorization) {}

  public FakeAiProvider() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          val headers = exchange.getRequestHeaders();
          calls.add(
              new Call(
                  exchange.getRequestURI().getPath(),
                  headers.getFirst("x-goog-api-key"),
                  headers.getFirst("x-api-key"),
                  headers.getFirst("Authorization")));
          val bytes = body.getBytes(StandardCharsets.UTF_8);
          val answerStatus = status;
          requests.add(
              new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          pause();
          exchange.sendResponseHeaders(answerStatus, bytes.length);
          try (val out = exchange.getResponseBody()) {
            out.write(bytes);
          }
        });
    server.start();
  }

  public String url() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  public void answer(final int nextStatus, final String nextBody) {
    status = nextStatus;
    body = nextBody;
    delayMs = 0;
    calls.clear();
    requests.clear();
  }

  /** Every later answer is this late, until {@link #answer} is set again. */
  public void delay(final long millis) {
    delayMs = millis;
  }

  private void pause() {
    try {
      Thread.sleep(delayMs);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** What each call sent, in the order of {@link #calls}. */
  public List<String> requests() {
    return requests;
  }

  public List<Call> calls() {
    return calls;
  }

  @Override
  public void close() {
    server.stop(0);
  }
}
