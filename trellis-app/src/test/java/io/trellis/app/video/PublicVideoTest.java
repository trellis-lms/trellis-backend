package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RequestAvailabilityRechecksUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RequestPendingSortsUseCase;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class PublicVideoTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String PUBLIC = "/api/videos/public";
  private static final String ADMIN = "/api/admin/videos";
  private static final String LIBRARY = "/api/video-study/me";

  @LocalServerPort private int port;

  private final TestApiClient http;
  // The shared database holds other tests' rows, so events are read per video.
  private final JdbcClient jdbc;
  private final MutableClock clock;
  private final RequestPendingSortsUseCase requestPendingSorts;
  private final RequestAvailabilityRechecksUseCase requestRechecks;

  @Test
  void onlyVideosKnownToBePublicEmbeddableAndUnrestrictedAreListed() throws Exception {
    // Given: one listable video and one for each reason not to list.
    val tag = tag();
    val listed = ready(video(tag, Map.of()));
    ready(video(tag, Map.of("privacy", "UNLISTED")));
    ready(video(tag, Map.of("privacy", "PRIVATE")));
    ready(video(tag, Map.of("embeddable", false)));
    ready(video(tag, Map.of("ageRestricted", true)));
    ready(Map.of("title", tag + " nothing known", "channelName", "Example"));
    requested(randomVideoId());

    // When
    val page = list("?q=" + tag);

    // Then
    assertEquals(1, page.path("total").asInt());
    val item = page.path("items").get(0);
    assertEquals(listed, item.path("videoId").asString());
    assertEquals("MANUAL", item.path("captionKind").asString());
    assertEquals("SHORT", item.path("lengthBand").asString());
    assertEquals(0, item.path("learners").asInt());
    assertFalse(item.has("kind") && !item.path("kind").isNull());
  }

  @Test
  void theListIsPagedSearchedFilteredAndOrderedByLearners() throws Exception {
    // Given: three videos, the second kept by two learners and the third by one.
    val tag = tag();
    val first = ready(video(tag, Map.of("durationSeconds", 100)));
    val second = ready(video(tag, Map.of("durationSeconds", 600)));
    val third = ready(video(tag, Map.of("durationSeconds", 1_800)), "ja", "GENERATED");
    val reader = learner();
    keep(reader, second);
    keep(reader, second);
    keep(learner(), second);
    keep(learner(), third);
    keep(reader, first);
    send("DELETE", LIBRARY + "/videos/" + first, reader, null);
    send("DELETE", LIBRARY + "/videos/" + first, reader, null);
    sort(first, Map.of("kind", "NEWS", "topic", "WORK", "level", "B1"));

    // When
    val pageOne = list("?q=" + tag + "&size=2");
    val pageTwo = list("?q=" + tag + "&size=2&page=1");

    // Then
    assertEquals(List.of(second, third), ids(pageOne));
    assertEquals(List.of(first), ids(pageTwo));
    assertEquals(3, pageTwo.path("total").asInt());
    assertEquals(2, pageOne.path("items").get(0).path("learners").asInt());
    assertEquals(0, pageTwo.path("items").get(0).path("learners").asInt());
    assertEquals(100, list("?size=1000").path("size").asInt());
    assertEquals(List.of(third), ids(list("?q=" + tag + "&language=ja")));
    assertEquals(List.of(third), ids(list("?q=" + tag + "&captionKind=GENERATED")));
    assertEquals(List.of(third), ids(list("?q=" + tag + "&length=LONG")));
    assertEquals(List.of(second), ids(list("?q=" + tag + "&length=MEDIUM")));
    assertEquals(
        List.of(first), ids(list("?q=" + tag + "&kind=NEWS&topic=WORK&level=B1&length=SHORT")));
    assertEquals(List.of(), ids(list("?q=" + tag + "%25")));
    val facets = list("?q=" + tag + "&language=ja").path("facets");
    assertEquals("ja", facets.path("language").get(0).path("value").asString());
    assertEquals(1, facets.path("language").size());
    assertEquals("NEWS", facets.path("kind").get(0).path("value").asString());
    assertEquals(3, facets.path("length").size());
  }

  @Test
  void theListCanBeReadNewestOrShortestFirst() throws Exception {
    // Given: listed in this order, the middle one the shortest and one of unknown length.
    val tag = tag();
    val longer = ready(video(tag, Map.of("durationSeconds", 1_800)));
    clock.advance(Duration.ofMinutes(1));
    val shortest = ready(video(tag, Map.of("durationSeconds", 100)));
    clock.advance(Duration.ofMinutes(1));
    val middle = ready(video(tag, Map.of("durationSeconds", 600)));
    keep(learner(), longer);

    // When & Then
    assertEquals(List.of(longer, middle, shortest), ids(list("?q=" + tag)));
    assertEquals(List.of(middle, shortest, longer), ids(list("?q=" + tag + "&sort=NEWEST")));
    assertEquals(List.of(shortest, middle, longer), ids(list("?q=" + tag + "&sort=SHORTEST")));
    assertEquals(List.of(middle), ids(list("?q=" + tag + "&sort=SHORTEST&size=1&page=1")));
    body(send("GET", PUBLIC + "?sort=RANDOM", learner(), null), HttpStatus.BAD_REQUEST);
  }

  @Test
  void sectionsCountEveryListedVideoOfATopicAndShowOnlyItsFirstOnes() throws Exception {
    // Given: three listed videos of one topic, one of another, one unlisted and one hidden.
    val tag = tag();
    val before = sections(10);
    val first = ready(video(tag, Map.of("durationSeconds", 100)));
    val second = ready(video(tag, Map.of("durationSeconds", 200)));
    val third = ready(video(tag, Map.of("durationSeconds", 300)));
    val other = ready(video(tag, Map.of()));
    val unlisted = ready(video(tag, Map.of("privacy", "UNLISTED")));
    for (final String id : List.of(first, second, third, unlisted)) {
      sort(id, Map.of("topic", "ANIMALS"));
    }
    sort(other, Map.of("topic", "LAW"));
    keep(learner(), third);

    // When
    val after = sections(2);

    // Then
    assertEquals(before.path("total").asInt() + 4, after.path("total").asInt());
    val animals = section(after, "ANIMALS");
    assertEquals(countOf(before, "ANIMALS") + 3, animals.path("count").asInt());
    assertEquals(2, animals.path("items").size());
    assertEquals(countOf(before, "LAW") + 1, countOf(after, "LAW"));
    var previous = Long.MAX_VALUE;
    for (final JsonNode each : after.path("sections")) {
      assertTrue(each.path("count").asLong() <= previous);
      previous = each.path("count").asLong();
    }
  }

  @Test
  void videosWithNoTopicAreTheLastGroupAndCanBeReadOnTheirOwn() throws Exception {
    // Given: one video with a topic, one the worker gave none and one it has not answered for.
    val tag = tag();
    val before = sections(12);
    val sorted = ready(video(tag, Map.of()));
    val unclear = ready(video(tag, Map.of()));
    clock.advance(Duration.ofMinutes(1));
    val waiting = ready(video(tag, Map.of()));
    sort(sorted, Map.of("topic", "LAW"));
    sort(unclear, Map.of("kind", "NEWS"));

    // When
    val after = sections(12);
    val grid = list("?q=" + tag + "&topic=OTHER&sort=NEWEST");

    // Then: every listed video is counted in one group, and the group without a topic is last.
    assertEquals(before.path("total").asInt() + 3, after.path("total").asInt());
    assertEquals(
        after.path("total").asLong(),
        after.path("sections").valueStream().mapToLong(s -> s.path("count").asLong()).sum());
    val groups = after.path("sections");
    assertEquals("OTHER", groups.get(groups.size() - 1).path("topic").asString());
    assertEquals(countOf(before, "OTHER") + 2, countOf(after, "OTHER"));
    assertEquals(List.of(waiting, unclear), ids(grid));
    assertEquals(2, grid.path("total").asInt());
    val topics = list("?q=" + tag).path("facets").path("topic");
    assertEquals("OTHER", topics.get(topics.size() - 1).path("value").asString());
    assertEquals(2, topics.get(topics.size() - 1).path("count").asInt());
  }

  @Test
  void everyWordTopicIsAPublicTopic() {
    for (final WordTopic topic : WordTopic.values()) {
      assertEquals(topic.name(), PublicVideoTopic.of(topic).name());
    }
    assertEquals(WordTopic.values().length + 1, PublicVideoTopic.values().length);
  }

  @Test
  void everyOutcomeIsKeptAndTheUnsureOnesAreListedForReview() throws Exception {
    // Given: one video for each way an attempt can end.
    val sure = ready(video(tag(), Map.of()));
    val guessed = ready(video(tag(), Map.of()));
    val unsortable = ready(video(tag(), Map.of()));
    val failed = ready(video(tag(), Map.of()));

    // When
    sort(sure, Map.of("topic", "LAW", "kind", "NEWS", "outcome", "SORTED"));
    sort(
        guessed,
        Map.of(
            "topic",
            "TECHNOLOGY",
            "outcome",
            "GUESSED",
            "detail",
            Map.of(
                "topics",
                List.of(
                    Map.of("value", "TECHNOLOGY", "score", 0.41),
                    Map.of("value", "WORK", "score", 0.37)),
                "topicMargin",
                0.1,
                "titleOnly",
                true)));
    sort(unsortable, Map.of("outcome", "NOT_SORTABLE"));
    sort(failed, Map.of("topic", "FOOD", "outcome", "SORTED"));
    fail(failed, sorter(), "httpx.ConnectError", HttpStatus.NO_CONTENT);

    // Then
    assertEquals("SORTED", sorting(sure).path("outcome").asString());
    val detail = sorting(guessed).path("detail");
    assertEquals("WORK", detail.path("topics").get(1).path("value").asString());
    assertTrue(detail.path("titleOnly").asBoolean());
    assertEquals("NOT_SORTABLE", sorting(unsortable).path("outcome").asString());
    assertEquals("FAILED", sorting(failed).path("outcome").asString());
    assertEquals(
        "httpx.ConnectError", sorting(failed).path("detail").path("errorClass").asString());
    assertEquals(1, list("?topic=FOOD&q=" + title(failed)).path("total").asInt());
    val review = ids(review());
    assertTrue(review.containsAll(List.of(guessed, unsortable, failed)));
    assertFalse(review.contains(sure));
    fail(failed, sorter(), "a message with spaces", HttpStatus.BAD_REQUEST);
  }

  @Test
  void anAdminsChoiceIsNeverReplacedBySorting() throws Exception {
    // Given: a guessed video whose topic an admin then chose.
    val videoId = ready(video(tag(), Map.of()));
    sort(videoId, Map.of("topic", "LAW", "kind", "NEWS", "outcome", "GUESSED"));
    choose(videoId, admin(), Map.of("topic", "ANIMALS"), HttpStatus.NO_CONTENT);

    // When: sorting runs again.
    sort(videoId, Map.of("topic", "FOOD", "kind", "VLOG", "outcome", "SORTED"));

    // Then: the chosen topic stays, the kind nobody chose follows, and it is off the review list.
    val item = list("?q=" + title(videoId)).path("items").get(0);
    assertEquals("ANIMALS", item.path("topic").asString());
    assertEquals("VLOG", item.path("kind").asString());
    assertEquals("ADMIN", sorting(videoId).path("topicChoice").asString());
    assertEquals("AUTOMATIC", sorting(videoId).path("kindChoice").asString());
    sort(videoId, Map.of("outcome", "NOT_SORTABLE"));
    assertFalse(ids(review()).contains(videoId));
    assertEquals(1, list("?topic=ANIMALS&q=" + title(videoId)).path("total").asInt());
    choose(videoId, admin(), Map.of(), HttpStatus.BAD_REQUEST);
    choose(videoId, learner(), Map.of("topic", "LAW"), HttpStatus.FORBIDDEN);
    choose(randomVideoId(), admin(), Map.of("topic", "LAW"), HttpStatus.NOT_FOUND);
  }

  @Test
  void aVideoIsSortedAgainOneRequestAtATime() throws Exception {
    // Given: a video whose first request is still out.
    val videoId = ready(video(tag(), Map.of()));
    resort(videoId, admin(), HttpStatus.CONFLICT);
    assertTrue(sorting(videoId).path("isSorting").asBoolean());
    sort(videoId, Map.of("outcome", "NOT_SORTABLE"));

    // When: asked twice.
    resort(videoId, admin(), HttpStatus.ACCEPTED);
    resort(videoId, admin(), HttpStatus.CONFLICT);

    // Then: one more request, and a lost one stops blocking.
    assertEquals(2, sortRequests(videoId));
    clock.advance(Duration.ofHours(2));
    resort(videoId, admin(), HttpStatus.ACCEPTED);
    assertEquals(3, sortRequests(videoId));
    resort(videoId, learner(), HttpStatus.FORBIDDEN);
    resort(randomVideoId(), admin(), HttpStatus.NOT_FOUND);
    body(send("GET", ADMIN + "/review", learner(), null), HttpStatus.FORBIDDEN);
    body(
        send("GET", ADMIN + "/sorting?videoIds=" + videoId, learner(), null), HttpStatus.FORBIDDEN);
    fail(videoId, learner(), "ValueError", HttpStatus.FORBIDDEN);
  }

  @Test
  void videosAreGroupedByWhatIsSpokenWithRegionsAndScriptsFolded() throws Exception {
    // Given: automatic captions in several variants, and a manual English track of an unknown
    // video.
    val tag = tag();
    val british = ready(video(tag, Map.of()), "en", "GENERATED", "en-GB");
    val american = ready(video(tag, Map.of()), "en", "GENERATED", "en-US");
    val simplified = ready(video(tag, Map.of()), "zh", "GENERATED", "zh-Hans");
    val traditional = ready(video(tag, Map.of()), "zh", "GENERATED", "zh-Hant");
    val unknown = ready(video(tag, Map.of()), "en", "MANUAL", "en");

    // When
    val all = list("?q=" + tag);

    // Then
    assertEquals(5, all.path("total").asInt());
    assertEquals(Map.of("en", 2, "zh", 2), languages(all));
    assertEquals(Set.of(british, american), Set.copyOf(ids(list("?q=" + tag + "&language=en"))));
    assertEquals(Set.of(british, american), Set.copyOf(ids(list("?q=" + tag + "&language=en-AU"))));
    assertEquals(
        Set.of(simplified, traditional), Set.copyOf(ids(list("?q=" + tag + "&language=zh-Hant"))));
    assertTrue(ids(all).contains(unknown));
    body(send("GET", PUBLIC + "?language=e1", learner(), null), HttpStatus.BAD_REQUEST);
  }

  @Test
  void theWorkersSpokenLanguageWinsAndATranslatedTrackNeverSetsIt() throws Exception {
    // Given: an Italian video whose only track is a manual English one.
    val tag = tag();
    val video = ready(video(tag, Map.of()), "en", "MANUAL", "en");
    val before = languages(list("?q=" + tag));

    // When: the worker reports, then answers again without being sure.
    sort(video, Map.of("spokenLanguage", "it-IT"));
    sort(video, Map.of("kind", "TALK"));
    complete(requested(video, "fr"), video(tag, Map.of()), "fr", "GENERATED");

    // Then
    val page = list("?q=" + tag);
    assertEquals(Map.of(), before);
    assertEquals(Map.of("it", 1), languages(page));
    assertEquals("it", page.path("items").get(0).path("spokenLanguage").asString());
    assertEquals(List.of(), ids(list("?q=" + tag + "&language=en")));
    val refused =
        send(
            "PUT", PUBLIC + "/" + video + "/groups", sorter(), Map.of("spokenLanguage", "Italian"));
    assertEquals(HttpStatus.BAD_REQUEST.value(), refused.statusCode(), refused.body());
  }

  @Test
  void aVideoWithSeveralTranscriptsIsOneRowAndCountedOnce() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()), "en", "GENERATED", "en");

    // When
    complete(requested(video, "ja"), video(tag, Map.of()), "ja", "MANUAL");

    // Then
    val page = list("?q=" + tag);
    assertEquals(List.of(video), ids(page));
    assertEquals(1, page.path("total").asInt());
    assertEquals(Map.of("en", 1), languages(page));
  }

  @Test
  void searchIgnoresAccentsAndCase() throws Exception {
    // Given
    val tag = tag();
    val video =
        ready(
            video(
                tag,
                Map.of("title", tag + " Đường phố Hà Nội", "channelName", tag + " Perché così")));

    // When & Then
    for (final String typed : List.of(" duong pho ha noi", " ĐƯỜNG PHỐ", " perche cosi")) {
      val query = URLEncoder.encode(tag + typed, StandardCharsets.UTF_8);
      assertEquals(List.of(video), ids(list("?q=" + query)), typed);
    }
  }

  @Test
  void importingTheBrowsersLibraryCountsEachVideoOnce() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    val reader = learner();
    val body =
        Map.of(
            "videos",
            List.of(Map.of("videoId", video, "title", "T", "lastOpenedAt", "2026-12-01T00:00:00Z")),
            "notes",
            List.of());

    // When
    body(send("POST", LIBRARY + "/import", reader, body), HttpStatus.OK);
    body(send("POST", LIBRARY + "/import", reader, body), HttpStatus.OK);
    keep(reader, video);

    // Then
    assertEquals(1, list("?q=" + tag).path("items").get(0).path("learners").asInt());
  }

  @Test
  void openingAListedVideoAsksNoProvider() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    val item = list("?q=" + tag).path("items").get(0);

    // When
    val byId =
        body(
            send("GET", TRANSCRIPTS + "/" + item.path("transcriptId").asString(), learner(), null),
            HttpStatus.OK);
    val byRequest =
        body(
            send(
                "POST",
                TRANSCRIPTS,
                learner(),
                Map.of("videoId", video, "language", item.path("language").asString())),
            HttpStatus.OK);

    // Then: the only request the worker ever got is the first one.
    assertEquals("READY", byId.path("status").asString());
    assertEquals(byId.path("id"), byRequest.path("id"));
    assertEquals(1, events("video.transcript.requested", "videoId", video).size());
  }

  @Test
  void aVideoAsksToBeSortedOnce() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()));

    // When: a second language becomes ready, and the job runs.
    complete(requested(video, "ja"), video(tag, Map.of()), "ja", "MANUAL");
    backfill();

    // Then
    val events = events("video.public.sort-requested", "videoId", video);
    assertEquals(1, events.size());
    assertTrue(events.getFirst().contains("\"textSample\": \"hello there\""), events.getFirst());
    assertTrue(events.getFirst().contains("\"availabilityKnown\": true"), events.getFirst());
  }

  @Test
  void aStoredVideoNobodyAskedForIsSortedAndListedOnceItsAvailabilityIsReported() throws Exception {
    // Given: a ready video from before availability was reported, never asked to be sorted.
    val tag = tag();
    val video = ready(Map.of("title", tag, "channelName", "Example"));
    jdbc.sql("DELETE FROM outbox_event WHERE aggregate_id = :id").param("id", video).update();
    jdbc.sql("UPDATE video_source SET sort_requested_at = NULL WHERE youtube_video_id = :id")
        .param("id", video)
        .update();

    // When
    backfill();
    backfill();
    val before = list("?q=" + tag).path("total").asInt();
    sort(
        video,
        Map.of(
            "availability",
            Map.of("privacy", "PUBLIC", "embeddable", true, "ageRestricted", false)));

    // Then
    val events = events("video.public.sort-requested", "videoId", video);
    assertEquals(1, events.size());
    assertTrue(events.getFirst().contains("\"availabilityKnown\": false"), events.getFirst());
    assertEquals(0, before);
    assertEquals(1, list("?q=" + tag).path("total").asInt());
  }

  @Test
  void aCheckAgainChangesOnlyAvailabilityAndAHiddenVideoCanReturn() throws Exception {
    // Given: a sorted, listed video, asked about longer ago than the wait.
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    sort(video, Map.of("kind", "STORY", "topic", "ARTS"));
    askedDaysAgo(video, 31);

    // When: it is found private, and much later public again.
    recheck();
    recheck();
    val requests = events("video.public.availability-requested", "videoId", video).size();
    check(video, Map.of("privacy", "PRIVATE"));
    val whilePrivate = list("?q=" + tag).path("total").asInt();
    askedDaysAgo(video, 31);
    recheck();
    val beforeItsTurn = events("video.public.availability-requested", "videoId", video).size();
    askedDaysAgo(video, 91);
    recheck();
    check(video, Map.of("privacy", "PUBLIC"));

    // Then: asked once per wait, never sorted again, and the groups are as they were.
    assertEquals(1, requests);
    assertEquals(1, beforeItsTurn);
    assertEquals(2, events("video.public.availability-requested", "videoId", video).size());
    assertEquals(1, events("video.public.sort-requested", "videoId", video).size());
    assertEquals(0, whilePrivate);
    val listed = list("?q=" + tag).path("items");
    assertEquals(1, listed.size());
    assertEquals("STORY", listed.get(0).path("kind").asString());
    assertEquals("ARTS", listed.get(0).path("topic").asString());
    body(
        send("PUT", PUBLIC + "/" + video + "/availability", learner(), Map.of()),
        HttpStatus.FORBIDDEN);
  }

  @Test
  void anAdminHidesAndShowsAVideoAndItsOwnersKeepIt() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    val owner = learner();
    keep(owner, video);
    val admin = admin();

    // When
    val noReason = send("PUT", ADMIN + "/" + video + "/visibility", admin, Map.of("hidden", true));
    body(hide(admin, video, true, "Not suitable"), HttpStatus.OK);
    sort(video, Map.of("kind", "VLOG"));
    val whileHidden = list("?q=" + tag).path("total").asInt();
    val hidden = body(send("GET", ADMIN + "/hidden?size=100", admin, null), HttpStatus.OK);
    val kept = body(send("GET", LIBRARY + "/videos/" + video, owner, null), HttpStatus.OK);
    body(hide(admin, video, false, null), HttpStatus.OK);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), noReason.statusCode(), noReason.body());
    assertEquals(0, whileHidden);
    assertTrue(
        hidden
            .path("items")
            .valueStream()
            .anyMatch(
                item ->
                    item.path("videoId").asString().equals(video)
                        && item.path("reason").asString().equals("Not suitable")));
    assertEquals(video, kept.path("videoId").asString());
    assertEquals(1, list("?q=" + tag).path("total").asInt());
    val missing = body(hide(admin, randomVideoId(), true, "x"), HttpStatus.NOT_FOUND);
    assertEquals("VIDEO_PUBLIC_NOT_FOUND", missing.path("code").asString());
  }

  @Test
  void aModeratorWhoDoesNotStudyStillReadsTheList() throws Exception {
    // Given: a role that only moderates.
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    val role = "moderator-" + tag;
    jdbc.sql("INSERT INTO role (name, created_at) VALUES (:name, CURRENT_TIMESTAMP)")
        .param("name", role)
        .update();
    jdbc.sql(
            "INSERT INTO role_permission (role_id, permission)"
                + " SELECT id, 'public-video:moderate' FROM role WHERE name = :name")
        .param("name", role)
        .update();

    // When
    val page =
        body(
            send("GET", PUBLIC + "?q=" + tag, jwt(UUID.randomUUID().toString(), role), null),
            HttpStatus.OK);

    // Then
    assertEquals(List.of(video), ids(page));
  }

  @Test
  void theWorkerWritesGroupsRepeatablyAndNobodyElseDoes() throws Exception {
    // Given
    val tag = tag();
    val video = ready(video(tag, Map.of()));
    val groups = Map.of("kind", "TALK", "level", "C1");
    val path = PUBLIC + "/" + video + "/groups";

    // When
    val once = body(send("PUT", path, sorter(), groups), HttpStatus.OK);
    val again = body(send("PUT", path, sorter(), groups), HttpStatus.OK);
    val unclear = body(send("PUT", path, sorter(), Map.of()), HttpStatus.OK);

    // Then
    assertEquals(once, again);
    assertFalse(unclear.has("kind") && !unclear.path("kind").isNull());
    body(send("PUT", path, learner(), groups), HttpStatus.FORBIDDEN);
    body(send("PUT", path, admin(), groups), HttpStatus.FORBIDDEN);
    body(send("GET", PUBLIC, sorter(), null), HttpStatus.FORBIDDEN);
    body(hide(learner(), video, true, "x"), HttpStatus.FORBIDDEN);
    body(hide(sorter(), video, true, "x"), HttpStatus.FORBIDDEN);
    body(send("GET", ADMIN + "/hidden", learner(), null), HttpStatus.FORBIDDEN);
    body(
        send("PUT", PUBLIC + "/" + randomVideoId() + "/groups", sorter(), groups),
        HttpStatus.NOT_FOUND);
  }

  @Test
  void aCheckTheDailyCapTurnedAwayIsAskedAgainTheNextDayAndNotBefore() throws Exception {
    // Given: a video still waiting for its first answer, and a listed one due for its recheck.
    val tag = tag();
    val waiting = ready(Map.of("title", tag, "channelName", "Example"));
    val listed = ready(video(tag(), Map.of()));
    askedDaysAgo(listed, 31);
    recheck();

    // When: the sorting worker finds the cap used up for both.
    defer(waiting, sorter(), HttpStatus.NO_CONTENT);
    defer(listed, sorter(), HttpStatus.NO_CONTENT);
    backfill();
    recheck();
    val sortsToday = events("video.public.sort-requested", "videoId", waiting).size();
    val checksToday = events("video.public.availability-requested", "videoId", listed).size();
    val dueAt =
        jdbc.sql(
                "SELECT availability_due_at = (date_trunc('day', now() AT TIME ZONE 'UTC')"
                    + " + interval '1 day') AT TIME ZONE 'UTC'"
                    + " FROM video_source WHERE youtube_video_id = :id")
            .param("id", waiting)
            .query(Boolean.class)
            .single();
    dayCameRound(waiting);
    dayCameRound(listed);
    backfill();
    backfill();
    recheck();
    recheck();

    // Then: each is asked once more, by the job that asked it before.
    assertTrue(dueAt);
    assertEquals(1, sortsToday);
    assertEquals(1, checksToday);
    assertEquals(2, events("video.public.sort-requested", "videoId", waiting).size());
    assertEquals(2, events("video.public.availability-requested", "videoId", listed).size());
    assertEquals(1, events("video.public.sort-requested", "videoId", listed).size());
    defer(listed, learner(), HttpStatus.FORBIDDEN);
  }

  @Test
  void aResultThatNamesNoAttemptIsRefused() throws Exception {
    // Given
    val transcriptId = requested(randomVideoId(), "en");

    // When, then: without it an answer to an earlier request could not be told from this one's.
    body(
        send(
            "PUT",
            TRANSCRIPTS + "/" + transcriptId + "/result",
            serviceJwt(UUID.randomUUID().toString(), "transcript-worker"),
            Map.of("outcome", "FAILED", "failureCode", "NO_CAPTIONS")),
        HttpStatus.BAD_REQUEST);
  }

  private void defer(final String videoId, final String token, final HttpStatus expected)
      throws Exception {
    val response = send("PUT", PUBLIC + "/" + videoId + "/availability/deferral", token, null);
    assertEquals(expected.value(), response.statusCode(), response.body());
  }

  private void dayCameRound(final String videoId) {
    jdbc.sql(
            "UPDATE video_source SET availability_due_at = now() - interval '1 second'"
                + " WHERE youtube_video_id = :id")
        .param("id", videoId)
        .update();
  }

  private void backfill() {
    requestPendingSorts.execute(RequestContext.system("test", clock), 1_000);
  }

  private JsonNode sorting(final String videoId) throws Exception {
    return body(send("GET", ADMIN + "/sorting?videoIds=" + videoId, admin(), null), HttpStatus.OK)
        .path("items")
        .get(0);
  }

  private JsonNode review() throws Exception {
    return body(send("GET", ADMIN + "/review?size=100", admin(), null), HttpStatus.OK);
  }

  // The title starts with the test's own tag, so a search finds just this video.
  private String title(final String videoId) {
    return jdbc.sql(
            "SELECT split_part(title, ' ', 1) FROM video_source WHERE youtube_video_id = :id")
        .param("id", videoId)
        .query(String.class)
        .single();
  }

  private int sortRequests(final String videoId) {
    return events("video.public.sort-requested", "videoId", videoId).size();
  }

  private void choose(
      final String videoId,
      final String token,
      final Map<String, Object> groups,
      final HttpStatus expected)
      throws Exception {
    val response = send("PUT", ADMIN + "/" + videoId + "/groups", token, groups);
    assertEquals(expected.value(), response.statusCode(), response.body());
  }

  private void resort(final String videoId, final String token, final HttpStatus expected)
      throws Exception {
    val response = send("POST", ADMIN + "/" + videoId + "/sort", token, null);
    assertEquals(expected.value(), response.statusCode(), response.body());
  }

  private void fail(
      final String videoId, final String token, final String errorClass, final HttpStatus expected)
      throws Exception {
    val response =
        send(
            "PUT",
            PUBLIC + "/" + videoId + "/sort-failure",
            token,
            Map.of("errorClass", errorClass));
    assertEquals(expected.value(), response.statusCode(), response.body());
  }

  private void recheck() {
    requestRechecks.execute(
        RequestContext.system("test", clock), Duration.ofDays(30), Duration.ofDays(90), 1_000);
  }

  private void askedDaysAgo(final String videoId, final int days) {
    jdbc.sql(
            "UPDATE video_source SET sort_requested_at = now() - make_interval(days => :days)"
                + " WHERE youtube_video_id = :id")
        .param("days", days)
        .param("id", videoId)
        .update();
  }

  private void check(final String videoId, final Map<String, Object> availability)
      throws Exception {
    val response = send("PUT", PUBLIC + "/" + videoId + "/availability", sorter(), availability);
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode(), response.body());
  }

  private static Map<String, Object> video(final String tag, final Map<String, Object> overrides) {
    final Map<String, Object> video = new HashMap<>();
    video.put("title", tag + " a talk");
    video.put("channelName", "Example Channel");
    video.put("privacy", "PUBLIC");
    video.put("embeddable", true);
    video.put("ageRestricted", false);
    video.putAll(overrides);
    return video;
  }

  private String ready(final Map<String, Object> video) throws Exception {
    return ready(video, "en", "MANUAL");
  }

  private String ready(final Map<String, Object> video, final String language, final String kind)
      throws Exception {
    return ready(video, language, kind, language);
  }

  private String ready(
      final Map<String, Object> video,
      final String language,
      final String kind,
      final String sourceLanguage)
      throws Exception {
    val videoId = randomVideoId();
    complete(requested(videoId, language), video, sourceLanguage, kind);
    return videoId;
  }

  private void requested(final String videoId) throws Exception {
    requested(videoId, "en");
  }

  private String requested(final String videoId, final String language) throws Exception {
    return body(
            send("POST", TRANSCRIPTS, learner(), Map.of("videoId", videoId, "language", language)),
            HttpStatus.ACCEPTED)
        .path("id")
        .asString();
  }

  private void complete(
      final String transcriptId,
      final Map<String, Object> video,
      final String language,
      final String kind)
      throws Exception {
    body(
        send(
            "PUT",
            TRANSCRIPTS + "/" + transcriptId + "/result",
            serviceJwt(UUID.randomUUID().toString(), "transcript-worker"),
            Map.of(
                "outcome",
                "READY",
                "video",
                video,
                "track",
                Map.of("kind", kind, "sourceLanguage", language),
                "segments",
                List.of(
                    Map.of("startMs", 0, "endMs", 900, "text", "hello"),
                    Map.of("startMs", 1_000, "endMs", 90_000, "text", "there")),
                "attempt",
                1)),
        HttpStatus.OK);
  }

  private void keep(final String token, final String videoId) throws Exception {
    body(
        send("PUT", LIBRARY + "/videos/" + videoId, token, Map.of("title", "Kept")), HttpStatus.OK);
  }

  private void sort(final String videoId, final Map<String, Object> groups) throws Exception {
    body(send("PUT", PUBLIC + "/" + videoId + "/groups", sorter(), groups), HttpStatus.OK);
  }

  private HttpResponse<String> hide(
      final String token, final String videoId, final boolean hidden, final String reason)
      throws Exception {
    final Map<String, Object> body = new HashMap<>();
    body.put("hidden", hidden);
    body.put("reason", reason);
    return send("PUT", ADMIN + "/" + videoId + "/visibility", token, body);
  }

  private JsonNode sections(final int size) throws Exception {
    return body(send("GET", PUBLIC + "/sections?size=" + size, learner(), null), HttpStatus.OK);
  }

  private static JsonNode section(final JsonNode view, final String topic) {
    for (final JsonNode each : view.path("sections")) {
      if (topic.equals(each.path("topic").asString())) {
        return each;
      }
    }
    return null;
  }

  private static int countOf(final JsonNode view, final String topic) {
    val found = section(view, topic);
    return found == null ? 0 : found.path("count").asInt();
  }

  private JsonNode list(final String query) throws Exception {
    return body(send("GET", PUBLIC + query, learner(), null), HttpStatus.OK);
  }

  private static List<String> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("videoId").asString()).toList();
  }

  private static Map<String, Integer> languages(final JsonNode page) {
    return page.path("facets")
        .path("language")
        .valueStream()
        .collect(
            Collectors.toMap(
                facet -> facet.path("value").asString(), facet -> facet.path("count").asInt()));
  }

  private List<String> events(final String type, final String field, final String value) {
    return jdbc.sql(
            "SELECT payload::text FROM outbox_event"
                + " WHERE event_type = :type AND payload->>:field = :value")
        .param("type", type)
        .param("field", field)
        .param("value", value)
        .query(String.class)
        .list();
  }

  private HttpResponse<String> send(
      final String method, final String path, final String token, final Object body)
      throws Exception {
    return http.request(port, method, path, token, body);
  }

  private JsonNode body(final HttpResponse<String> response, final HttpStatus expected) {
    return http.assertJsonBody(response, expected.value());
  }

  private static String tag() {
    return "tag" + randomVideoId();
  }

  private static String randomVideoId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String sorter() {
    return serviceJwt(UUID.randomUUID().toString(), "video-sort-worker");
  }
}
