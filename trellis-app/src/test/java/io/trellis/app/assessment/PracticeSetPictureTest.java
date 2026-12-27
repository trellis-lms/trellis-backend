package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.media.MediaApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.media.application.usecase.PurgeUnusedMediaUseCase;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/** The pictures of a learner's own sets: who sees them and how long they are kept. */
@SecurityTestContext
@RequiredArgsConstructor
class PracticeSetPictureTest {
  private static final String SETS = "/api/me/practice-sets";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final PurgeUnusedMediaUseCase purge;
  private AssessmentApi api;
  private MediaApi media;

  @BeforeEach
  void createDrivers() {
    api = new AssessmentApi(http, identities, port);
    media = new MediaApi(http, port);
  }

  @Test
  void onlyTheAuthorReadsAPictureAndNobodyElseCanPutItInASet() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val other = api.person(LEARNER_ROLE);
    val teacher = api.teacher();
    val picture = upload(author);
    create(author, showing(picture));

    // When
    val stolen = api.post(other, SETS, content(showing(picture)));

    // Then
    assertEquals(200, url(author, picture));
    assertEquals(404, url(other, picture));
    assertEquals(404, url(teacher, picture));
    assertEquals(422, stolen.statusCode(), stolen.body());
    assertEquals(0, http.assertJsonBody(api.get(other, SETS), 200).path("items").size());
  }

  @Test
  void aPictureIsKeptWhileASetNamesItAndRemovedAfterTheLastOneLetsGo() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val shared = upload(author);
    val replaced = upload(author);
    val first = create(author, showing(shared) + showing(replaced));
    val second = create(author, showing(shared));

    // When
    clock.advance(Duration.ofHours(25));
    purgeAll();
    val whileNamed = List.of(url(author, shared), url(author, replaced));
    http.assertJsonBody(api.put(author, SETS + "/" + first, 1, content("no picture")), 200);
    purgeAll();
    val afterUpdate = List.of(url(author, shared), url(author, replaced));
    delete(author, second);
    purgeAll();

    // Then
    assertEquals(List.of(200, 200), whileNamed);
    assertEquals(List.of(200, 404), afterUpdate);
    assertEquals(404, url(author, shared));
  }

  @Test
  void anUploadNoSetTookIsRemovedOnceTheGracePeriodPasses() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val pasted = upload(author);
    val bytes = http.assertJsonBody(media.url(author.token(), pasted), 200).path("url").asString();

    // When
    clock.advance(Duration.ofHours(23));
    purgeAll();
    val withinGrace = url(author, pasted);
    clock.advance(Duration.ofHours(2));
    purgeAll();
    val again = purge.execute(RequestContext.system("media-purge-test", clock));

    // Then
    assertEquals(200, withinGrace);
    assertEquals(404, url(author, pasted));
    assertEquals(404, MediaApi.fetch(bytes).statusCode());
    assertEquals(0, again);
  }

  @Test
  void aPictureOnlyTheWritingBrowserHoldsStaysInTheText() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);

    // When
    val saved = api.post(author, SETS, content("![p](img:local-k3f9a2x1)"));

    // Then
    assertEquals(201, saved.statusCode(), saved.body());
  }

  @Test
  void aSetWithMorePicturesThanAllowedIsRefused() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val text = IntStream.rangeClosed(1, 51).mapToObj(n -> showing(String.valueOf(n))).toList();

    // When
    val refused = api.post(author, SETS, content(String.join("", text)));

    // Then
    assertEquals(400, refused.statusCode(), refused.body());
  }

  @Test
  void setsActiveAtTheSameInstantArePagedWithoutRepeatsOrGaps() throws Exception {
    // Given the clock stands still, so every set carries the same activity time
    val author = api.person(LEARNER_ROLE);
    val made = new ArrayList<String>();
    for (int index = 0; index < 7; index++) {
      made.add(create(author, "same instant"));
    }

    // When
    val seen = new ArrayList<String>();
    var page = http.assertJsonBody(api.get(author, SETS + "?first=2"), 200);
    page.path("items").forEach(item -> seen.add(item.path("id").asString()));
    while (page.path("hasNext").asBoolean()) {
      page =
          http.assertJsonBody(
              api.get(author, SETS + "?first=2&after=" + page.path("nextCursor").asString()), 200);
      page.path("items").forEach(item -> seen.add(item.path("id").asString()));
    }

    // Then
    assertEquals(made.reversed(), seen);
  }

  private String upload(final Person who) throws Exception {
    return media.upload(who.token(), MediaApi.PNG, MediaApi.png(3, 3)).path("id").asString();
  }

  private int url(final Person who, final String picture) throws Exception {
    return media.url(who.token(), picture).statusCode();
  }

  private String create(final Person who, final String text) throws Exception {
    final HttpResponse<String> response =
        api.post(who, SETS, content(text), UUID.randomUUID().toString());
    return http.assertJsonBody(response, 201).path("id").asString();
  }

  private void delete(final Person who, final String set) throws Exception {
    val response = http.request(port, "DELETE", SETS + "/" + set, who.token(), null);
    assertEquals(204, response.statusCode(), response.body());
  }

  private void purgeAll() {
    while (purge.execute(RequestContext.system("media-purge-test", clock)) > 0) {
      // Each call removes one batch.
    }
  }

  private static String showing(final String picture) {
    return "![p](img:" + picture + ")";
  }

  private static Map<String, Object> content(final String text) {
    return Map.of(
        "title",
        "Pictures",
        "subject",
        "",
        "text",
        text,
        "questions",
        List.of(Map.of("content", "[\"" + text + "\",[],\"\"]")));
  }
}
