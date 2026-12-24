package io.trellis.app.media;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.media.application.usecase.PurgeUnusedMediaUseCase;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/** The clean-up of unused pictures, with a moved clock, against PostgreSQL and MinIO. */
@SecurityTestContext
@RequiredArgsConstructor
class MediaPurgeTest {
  private static final String TEACHER = "instructor";
  private static final String EXAMS = "/api/question-sets";
  private static final int BATCH = 100;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final PurgeUnusedMediaUseCase purge;
  private final MutableClock clock;
  private MediaApi api;

  @BeforeEach
  void createDriver() {
    api = new MediaApi(http, port);
  }

  @Test
  void onlyUnconfirmedAndUnreferencedPicturesAreRemovedOnceOldEnough() throws Exception {
    // Given
    val teacher = teacher();
    val used = api.upload(teacher, MediaApi.PNG, MediaApi.png(3, 3)).path("id").asString();
    val unused = api.upload(teacher, MediaApi.PNG, MediaApi.png(3, 3)).path("id").asString();
    val pending =
        http.assertJsonBody(api.requestUpload(teacher, MediaApi.PNG, 10), 201)
            .path("id")
            .asString();
    val unusedLink = http.assertJsonBody(api.url(teacher, unused), 200).path("url").asString();
    saveExamShowing(teacher, used);

    // When
    clock.advance(Duration.ofHours(2));
    purgeAll();
    val afterTwoHours =
        List.of(
            api.url(teacher, used).statusCode(),
            api.url(teacher, unused).statusCode(),
            api.complete(teacher, pending).statusCode());
    clock.advance(Duration.ofHours(23));
    purgeAll();

    // Then
    assertEquals(List.of(200, 200, 404), afterTwoHours);
    assertEquals(200, api.url(teacher, used).statusCode());
    assertEquals(404, api.url(teacher, unused).statusCode());
    assertEquals(404, MediaApi.fetch(unusedLink).statusCode());
  }

  private void purgeAll() {
    int looked;
    do {
      looked = purge.execute(RequestContext.system("media-purge-test", clock));
    } while (looked == BATCH);
  }

  private void saveExamShowing(final String teacher, final String mediaId) throws Exception {
    val question = Map.of("type", "ESSAY", "prompt", "Describe ![picture](img:" + mediaId + ")");
    val exam =
        Map.of(
            "title",
            "Kept",
            "essayRubricLabel",
            "Rubric",
            "sections",
            List.of(
                Map.of(
                    "title",
                    "Part 1",
                    "items",
                    List.of(Map.of("points", 1, "question", question)))));
    http.assertJsonBody(http.request(port, "POST", EXAMS, teacher, exam), 201);
  }

  private String teacher() {
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    return TestJwtIssuer.jwt(subject, TEACHER);
  }
}
