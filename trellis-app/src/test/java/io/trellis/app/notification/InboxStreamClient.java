package io.trellis.app.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import lombok.val;
import tools.jackson.databind.json.JsonMapper;

/** Reads the inbox stream over real HTTP, the way a browser's {@code EventSource} would. */
final class InboxStreamClient implements AutoCloseable {
  private static final long WAIT_SECONDS = 15;
  private static final String DATA = "data:";

  private final HttpClient client;
  private final InputStream body;
  private final BlockingQueue<Integer> unreadCounts = new LinkedBlockingQueue<>();

  private final CountDownLatch ended = new CountDownLatch(1);

  private InboxStreamClient(
      final HttpClient client, final InputStream body, final JsonMapper json) {
    this.client = client;
    this.body = body;
    Thread.ofVirtual().start(() -> read(json));
  }

  static InboxStreamClient open(final int port, final String bearer, final JsonMapper json)
      throws Exception {
    val client = HttpClient.newHttpClient();
    val request =
        HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/notification-inbox/stream"))
            .header("Authorization", "Bearer " + bearer)
            .header("Accept", "text/event-stream")
            .build();
    val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

    assertEquals(200, response.statusCode());
    return new InboxStreamClient(client, response.body(), json);
  }

  int nextUnreadCount() throws InterruptedException {
    val count = unreadCounts.poll(WAIT_SECONDS, TimeUnit.SECONDS);
    assertNotNull(count, "no inbox-changed event arrived");
    return count;
  }

  void awaitEnd() throws InterruptedException {
    assertTrue(ended.await(WAIT_SECONDS, TimeUnit.SECONDS), "the stream is still open");
  }

  @Override
  public void close() throws IOException {
    body.close();
    client.shutdownNow();
  }

  private void read(final JsonMapper json) {
    try (val lines = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
      lines
          .lines()
          .filter(line -> line.startsWith(DATA))
          .map(line -> json.readTree(line.substring(DATA.length())))
          .forEach(signal -> unreadCounts.add(signal.path("unreadCount").asInt()));
    } catch (IOException | RuntimeException closed) {
      // Closing the stream ends the read.
    } finally {
      ended.countDown();
    }
  }
}
