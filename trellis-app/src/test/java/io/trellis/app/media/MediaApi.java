package io.trellis.app.media;

import io.trellis.app.support.TestApiClient;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import lombok.val;
import tools.jackson.databind.JsonNode;

/** HTTP driver for pictures: the API calls and the browser's own PUT and GET to storage. */
@RequiredArgsConstructor
public final class MediaApi {
  public static final String UPLOADS = "/api/media/uploads";
  public static final String PNG = "image/png";

  private final TestApiClient http;
  private final int port;

  /** A real PNG of the given size, as a browser would send it. */
  public static byte[] png(final int width, final int height) throws Exception {
    val image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    val bytes = new ByteArrayOutputStream();
    ImageIO.write(image, "png", bytes);
    return bytes.toByteArray();
  }

  public HttpResponse<String> requestUpload(
      final String token, final String contentType, final long sizeBytes) throws Exception {
    return http.request(
        port, "POST", UPLOADS, token, Map.of("contentType", contentType, "sizeBytes", sizeBytes));
  }

  public HttpResponse<String> complete(final String token, final String id) throws Exception {
    return http.request(port, "POST", UPLOADS + "/" + id + "/complete", token, null);
  }

  public HttpResponse<String> url(final String token, final String id) throws Exception {
    return http.request(port, "GET", "/api/media/" + id + "/url", token, null);
  }

  /** The browser's PUT to the presigned URL, with the headers the API asked for. */
  public static HttpResponse<String> put(final JsonNode upload, final byte[] bytes)
      throws Exception {
    val request =
        HttpRequest.newBuilder(URI.create(upload.path("uploadUrl").asString()))
            .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes));
    upload
        .path("headers")
        .properties()
        .forEach(header -> request.header(header.getKey(), header.getValue().asString()));
    try (val client = HttpClient.newHttpClient()) {
      return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
  }

  public static HttpResponse<byte[]> fetch(final String url) throws Exception {
    try (val client = HttpClient.newHttpClient()) {
      return client.send(
          HttpRequest.newBuilder(URI.create(url)).GET().build(),
          HttpResponse.BodyHandlers.ofByteArray());
    }
  }

  /** Requests, PUTs and confirms a picture; answers the confirmed view. */
  public JsonNode upload(final String token, final String declaredType, final byte[] bytes)
      throws Exception {
    val upload = http.assertJsonBody(requestUpload(token, declaredType, bytes.length), 201);
    val stored = put(upload, bytes);
    if (stored.statusCode() != 200) {
      throw new AssertionError(
          "storage refused the PUT: " + stored.statusCode() + " " + stored.body());
    }
    return http.assertJsonBody(complete(token, upload.path("id").asString()), 200);
  }
}
