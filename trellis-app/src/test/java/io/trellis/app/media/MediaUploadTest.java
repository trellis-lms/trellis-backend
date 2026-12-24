package io.trellis.app.media;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Presigned picture uploads against real HTTP, PostgreSQL and MinIO. */
@SecurityTestContext
@RequiredArgsConstructor
class MediaUploadTest {
  private static final String TEACHER = "instructor";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private MediaApi api;

  @BeforeEach
  void createDriver() {
    api = new MediaApi(http, port);
  }

  @Test
  void aPngDeclaredAsJpegIsStoredAsPngAndReadBackThroughAShortLink() throws Exception {
    // Given
    val teacher = teacher();
    val bytes = MediaApi.png(40, 30);

    // When
    val stored = api.upload(teacher, "image/jpeg", bytes);

    // Then
    assertEquals(MediaApi.PNG, stored.path("contentType").asString());
    assertEquals(40, stored.path("width").asInt());
    assertEquals(30, stored.path("height").asInt());
    val link = http.assertJsonBody(api.url(teacher, stored.path("id").asString()), 200);
    val read = MediaApi.fetch(link.path("url").asString());
    assertEquals(200, read.statusCode());
    assertArrayEquals(bytes, read.body());
  }

  @Test
  void svgAndOversizedUploadsAreRefusedBeforeAnyByteIsSent() throws Exception {
    // Given
    val teacher = teacher();

    // When
    val svg = api.requestUpload(teacher, "image/svg+xml", 100);
    val huge = api.requestUpload(teacher, MediaApi.PNG, 6L * 1024 * 1024);

    // Then
    assertEquals(422, svg.statusCode());
    assertEquals("MEDIA_TYPE_NOT_ALLOWED", http.assertJsonBody(svg, 422).path("code").asString());
    assertEquals("MEDIA_TOO_LARGE", http.assertJsonBody(huge, 413).path("code").asString());
  }

  @Test
  void textNamedAsAPictureIsRemovedWhenTheUploadIsConfirmed() throws Exception {
    // Given
    val teacher = teacher();
    val bytes = "<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes(StandardCharsets.UTF_8);
    val upload = http.assertJsonBody(api.requestUpload(teacher, MediaApi.PNG, bytes.length), 201);
    MediaApi.put(upload, bytes);
    val id = upload.path("id").asString();

    // When
    val refused = api.complete(teacher, id);

    // Then
    assertEquals(
        "MEDIA_TYPE_NOT_ALLOWED", http.assertJsonBody(refused, 422).path("code").asString());
    assertEquals(404, api.complete(teacher, id).statusCode());
    assertEquals(404, api.url(teacher, id).statusCode());
  }

  @Test
  void theSignedUploadAcceptsOnlyTheDeclaredSize() throws Exception {
    // Given
    val teacher = teacher();
    val upload = http.assertJsonBody(api.requestUpload(teacher, MediaApi.PNG, 100), 201);

    // When
    val stored = MediaApi.put(upload, MediaApi.png(400, 400));

    // Then
    assertEquals(403, stored.statusCode());
    assertEquals(
        "MEDIA_UPLOAD_INCOMPLETE",
        http.assertJsonBody(api.complete(teacher, upload.path("id").asString()), 422)
            .path("code")
            .asString());
  }

  @Test
  void anotherTeacherGetsNotFoundForSomeoneElsesPicture() throws Exception {
    // Given
    val owner = teacher();
    val other = teacher();
    val id = api.upload(owner, MediaApi.PNG, MediaApi.png(8, 8)).path("id").asString();

    // When
    val link = api.url(other, id);
    val confirm = api.complete(other, id);

    // Then
    assertEquals("MEDIA_NOT_FOUND", http.assertJsonBody(link, 404).path("code").asString());
    assertEquals(404, confirm.statusCode());
    assertEquals(200, api.url(owner, id).statusCode());
  }

  @Test
  void confirmingTwiceAnswersTheSamePicture() throws Exception {
    // Given
    val teacher = teacher();
    val first = api.upload(teacher, MediaApi.PNG, MediaApi.png(5, 7));

    // When
    val again = http.assertJsonBody(api.complete(teacher, first.path("id").asString()), 200);

    // Then
    assertEquals(first, again);
  }

  private String teacher() {
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    return TestJwtIssuer.jwt(subject, TEACHER);
  }
}
