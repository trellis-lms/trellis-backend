package io.trellis.app.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.val;

/**
 * Stands in for English Wiktionary with answers recorded from it (src/test/resources/wiktionary),
 * cut down to what a lookup reads. A page not recorded does not exist, and until {@link #serve} no
 * page does.
 */
public final class FakeWiktionary implements AutoCloseable {
  private static final String PREFIX = "/api/rest_v1/page/";

  private final HttpServer server;
  private final List<String> requests = new CopyOnWriteArrayList<>();
  private volatile int status = 404;

  public FakeWiktionary() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::answer);
    server.start();
  }

  public String url() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  /** Answers with the recorded pages. */
  public void serve() {
    status = 200;
  }

  /** Every later page is refused with {@code next}, without asking to wait. */
  public void refuse(final int next) {
    status = next;
  }

  /** The {@code kind/title} of every page asked for. */
  public List<String> requests() {
    return requests;
  }

  @Override
  public void close() {
    server.stop(0);
  }

  private void answer(final HttpExchange exchange) throws IOException {
    val page = exchange.getRequestURI().getPath().substring(PREFIX.length());
    requests.add(page);
    val file = page + (page.startsWith("html/") ? ".html" : ".json");
    val recorded = FakeWiktionary.class.getResourceAsStream("/wiktionary/" + file);

    try (exchange;
        recorded) {
      if (status != 200) {
        exchange.getResponseHeaders().add("Retry-After", "0");
        exchange.sendResponseHeaders(status, -1);
      } else if (recorded == null) {
        exchange.sendResponseHeaders(404, -1);
      } else {
        val body = recorded.readAllBytes();
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
      }
    }
  }
}
