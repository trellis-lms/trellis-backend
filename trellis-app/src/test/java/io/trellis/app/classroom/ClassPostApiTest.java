package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.MY_CLASSES;
import static io.trellis.app.classroom.ClassroomApi.classPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.classroom.ClassroomApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.id.UuidV7;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.envelope.EventEnvelope;
import io.trellis.platform.events.transport.EventTransport;
import io.trellis.platform.events.transport.OutboundEvent;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Posts of a class against real HTTP and PostgreSQL: the teacher writes, the students read. */
@SecurityTestContext
@RequiredArgsConstructor
class ClassPostApiTest {
  private static final String POSTS = "/api/class-posts";
  private static final String MY_POSTS = "/api/me/class-posts";
  private static final Duration WAIT = Duration.ofSeconds(20);

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final EventTransport transport;
  private ClassroomApi api;

  @BeforeEach
  void createDriver() {
    api = new ClassroomApi(http, identities, port);
  }

  @Test
  void onePostIsWrittenPerClassAndStudentsReadOnlyThePublishedOnes() throws Exception {
    // Given
    val teacher = api.teacher();
    val first = api.createClass(teacher, "Lớp một");
    val second = api.createClass(teacher, "Lớp hai");

    // When
    val published =
        api.json(
            api.post(
                teacher, POSTS, post("  Thông báo  ", "Dòng 1\n\tDòng 2  ", true, first, second)),
            201);
    val draft = write(teacher, first, "Bản nháp", false);
    val student = joined(teacher, first);
    val mine = api.json(api.get(student, myPostsOf(first)), 200).path("items");
    val one = api.json(api.get(student, MY_POSTS + "/" + id(published.get(0))), 200);
    val hidden = api.get(student, MY_POSTS + "/" + id(draft));
    val otherClass = api.get(student, MY_POSTS + "/" + id(published.get(1)));
    val otherList = api.get(student, myPostsOf(second));

    // Then
    assertEquals(2, published.size());
    assertEquals(id(first), published.get(0).path("classId").asString());
    assertEquals(id(second), published.get(1).path("classId").asString());
    assertEquals("Thông báo", published.get(0).path("title").asString());
    assertEquals("Dòng 1\n\tDòng 2", published.get(0).path("body").asString());
    assertEquals("PUBLISHED", published.get(0).path("state").asString());
    assertFalse(published.get(0).path("publishedAt").isNull());
    assertTrue(draft.path("publishedAt").isNull());
    assertEquals(1, mine.size());
    assertEquals(id(published.get(0)), id(mine.get(0)));
    assertEquals("Lớp một", one.path("className").asString());
    assertEquals(id(first), one.path("classId").asString());
    assertTrue(one.has("authorName"));
    assertEquals(404, hidden.statusCode());
    assertEquals(404, otherClass.statusCode());
    assertEquals(404, otherList.statusCode());
  }

  @Test
  void titleAndBodyAreCheckedAndNothingIsWrittenWhenTheyAreRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp kiểm tra");
    val manyClasses = new ArrayList<String>();
    for (int i = 1; i <= 51; i++) {
      manyClasses.add(String.valueOf(i));
    }

    // When
    final List<HttpResponse<String>> refused =
        List.of(
            api.post(teacher, POSTS, post("   ", "b", true, created)),
            api.post(teacher, POSTS, post("t".repeat(161), "b", true, created)),
            api.post(teacher, POSTS, post("t", "  ", true, created)),
            api.post(teacher, POSTS, post("t", "b".repeat(10_001), true, created)),
            api.post(teacher, POSTS, post("t", "bell\u0007", true, created)),
            api.post(teacher, POSTS, post("nul\u0000", "b", true, created)),
            api.post(teacher, POSTS, post("t", "b", true)),
            api.post(
                teacher,
                POSTS,
                Map.of("classIds", manyClasses, "title", "t", "body", "b", "publish", true)));
    val atLimit =
        api.post(teacher, POSTS, post("🎓".repeat(160), "b".repeat(10_000), false, created));

    // Then
    refused.forEach(response -> assertEquals(400, response.statusCode(), response.body()));
    assertEquals(201, atLimit.statusCode(), atLimit.body());
    assertEquals(1, postsOf(teacher, created, "").size());
  }

  @Test
  void aTitleIsOneLine() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp một dòng");

    // When
    final List<HttpResponse<String>> refused =
        List.of("a\nb", "a\rb", "a\tb", "a\u2028b", "a\u2029b").stream()
            .map(title -> send(teacher, post(title, "b", true, created)))
            .toList();

    // Then
    for (val response : refused) {
      assertEquals(400, response.statusCode(), response.body());
      val violation = json.readTree(response.body()).path("errors").get(0);
      assertEquals("title", violation.path("field").asString());
      assertEquals("INVALID_CHARACTER", violation.path("code").asString());
    }
    assertEquals(0, postsOf(teacher, created, "").size());
  }

  @Test
  void aCommandThatChangesNothingWritesNoAuditRow() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp không đổi");
    val target = write(teacher, created, "p", true);
    api.json(api.put(teacher, path(target) + "/pin", 1, null), 200);

    // When
    api.json(api.put(teacher, path(target) + "/pin", 2, null), 200);
    api.json(api.put(teacher, path(target), 2, content(" p ", "b")), 200);
    api.json(deleteIfMatch(teacher, path(target) + "/pin", 2), 200);
    api.json(deleteIfMatch(teacher, path(target) + "/pin", 3), 200);

    // Then
    assertEquals(
        List.of("class_post.created", "class_post.pinned", "class_post.unpinned"),
        auditedActions(target));
  }

  @Test
  void aClassThatIsNotAllowedStopsEveryPostOfTheRequest() throws Exception {
    // Given
    val teacher = api.teacher();
    val own = api.createClass(teacher, "Lớp mình");
    val archived = api.createClass(teacher, "Lớp đã lưu");
    api.json(api.postIfMatch(teacher, classPath(archived) + "/archive", 1), 200);
    val foreign = api.createClass(api.teacher(), "Lớp người khác");

    // When
    val withForeign = api.post(teacher, POSTS, post("t", "b", true, own, foreign));
    val withArchived = api.post(teacher, POSTS, post("t", "b", true, own, archived));

    // Then
    assertEquals(404, withForeign.statusCode());
    assertEquals("CLASS_NOT_FOUND", code(withForeign));
    assertEquals(409, withArchived.statusCode());
    assertEquals("CLASS_ARCHIVED", code(withArchived));
    assertEquals(0, postsOf(teacher, own, "").size());
    assertEquals(0, noticesFor(own).size());
  }

  @Test
  void aReplayedCreateWritesAndTellsOnce() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp gửi lại");
    joined(teacher, created);
    val key = UUID.randomUUID().toString();
    val request = post("t", "b", true, created);

    // When
    val first = api.json(api.postWithKey(teacher, POSTS, request, key), 201);
    val again = api.json(api.postWithKey(teacher, POSTS, request, key), 201);

    // Then
    assertEquals(first, again);
    assertEquals(1, postsOf(teacher, created, "").size());
    assertEquals(1, noticesFor(created).size());
  }

  @Test
  void publishingTellsActiveMembersOnceAndADraftTellsNobody() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp nhận tin");
    val student = joined(teacher, created);
    val removed = joined(teacher, created);
    assertEquals(
        204, api.delete(teacher, classPath(created) + "/members/" + removed.id()).statusCode());

    // When
    val draft = write(teacher, created, "Lịch kiểm tra", false);
    api.json(api.put(teacher, path(draft), 1, content("Lịch kiểm tra", "Mới")), 200);
    val beforePublishing = noticesFor(created);
    val published = api.json(api.postIfMatch(teacher, path(draft) + "/publication", 2), 200);
    val twice = api.postIfMatch(teacher, path(draft) + "/publication", 3);
    val stale = api.postIfMatch(teacher, path(draft) + "/publication", 2);
    api.json(api.put(teacher, path(draft), 3, content("Lịch thi", "Mới")), 200);
    api.json(api.put(teacher, path(draft) + "/pin", 4, null), 200);
    val notices = noticesFor(created);

    // Then
    assertTrue(beforePublishing.isEmpty());
    assertEquals(409, twice.statusCode());
    assertEquals("CLASS_POST_ALREADY_PUBLISHED", code(twice));
    assertEquals(412, stale.statusCode());
    assertEquals(1, notices.size());
    val notice = notices.getFirst();
    assertEquals(List.of(student.id().toString()), notice.recipientIds());
    assertEquals("Lịch kiểm tra", notice.subject());
    assertEquals("Lớp nhận tin", notice.context());
    assertEquals(id(published), notice.targetId());
    assertEquals(id(published), notice.dedupeKey());

    val event = event(notice);
    transport.send(List.of(event), WAIT);
    transport.send(List.of(event(notice)), WAIT);
    Awaitility.await().atMost(WAIT).until(() -> itemsOf(student.id()) > 0);
    Awaitility.await()
        .during(Duration.ofSeconds(1))
        .atMost(WAIT)
        .until(() -> itemsOf(student.id()) == 1);
  }

  @Test
  void onlyAChangedPublishedPostIsMarkedEdited() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp sửa bài");
    val draft = write(teacher, created, "Nháp", false);
    val published = write(teacher, created, "Đã đăng", true);

    // When
    val editedDraft = api.json(api.put(teacher, path(draft), 1, content("Nháp 2", "b")), 200);
    val unchanged = api.json(api.put(teacher, path(published), 1, content(" Đã đăng ", "b")), 200);
    val edited = api.json(api.put(teacher, path(published), 1, content("Đã sửa", "b")), 200);
    val stale = api.put(teacher, path(published), 1, content("Muộn", "b"));
    val invalid = api.put(teacher, path(published), 2, content(" ", "b"));
    val read = api.get(teacher, path(published));

    // Then
    assertTrue(editedDraft.path("editedAt").isNull());
    assertTrue(unchanged.path("editedAt").isNull());
    assertEquals(1, unchanged.path("version").asLong());
    assertFalse(edited.path("editedAt").isNull());
    assertEquals(412, stale.statusCode());
    assertEquals("CLASS_VERSION_MISMATCH", code(stale));
    assertEquals(400, invalid.statusCode());
    assertEquals("Đã sửa", api.json(read, 200).path("title").asString());
    assertEquals("\"2\"", read.headers().firstValue("ETag").orElseThrow());
  }

  @Test
  void pinnedPostsComeFirstAndPagesFollowTheSameOrder() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp thứ tự");
    val student = joined(teacher, created);
    val oldest = write(teacher, created, "p1", true);
    val middle = write(teacher, created, "p2", true);
    write(teacher, created, "p3", true);
    val draft = write(teacher, created, "nháp", false);
    api.json(api.put(teacher, path(middle) + "/pin", 1, null), 200);
    val pinned = api.json(api.put(teacher, path(oldest) + "/pin", 1, null), 200);

    // When
    val all = titles(postsOf(teacher, created, ""));
    val drafts = titles(postsOf(teacher, created, "?state=DRAFT"));
    val published = titles(postsOf(teacher, created, "?state=PUBLISHED"));
    val paged = paged(teacher, classPath(created) + "/posts");
    val mine = paged(student, myPostsOf(created));
    val badCursor = api.get(teacher, classPath(created) + "/posts?after=nonsense");

    // Then
    assertTrue(pinned.path("pinned").asBoolean());
    assertTrue(pinned.path("editedAt").isNull());
    assertEquals(List.of("p1", "p2", "nháp", "p3"), all);
    assertEquals(List.of("nháp"), drafts);
    assertEquals(List.of("p1", "p2", "p3"), published);
    assertEquals(all, paged);
    assertEquals(published, mine);
    assertEquals(400, badCursor.statusCode());
    assertEquals(id(draft), id(postsOf(teacher, created, "?state=DRAFT").get(0)));
  }

  @Test
  void aClassHoldsThreePinnedPosts() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp ghim");
    val posts = new ArrayList<JsonNode>();
    for (int i = 0; i < 4; i++) {
      posts.add(write(teacher, created, "p" + i, true));
    }
    val draft = write(teacher, created, "nháp", false);
    for (int i = 0; i < 3; i++) {
      api.json(api.put(teacher, path(posts.get(i)) + "/pin", 1, null), 200);
    }

    // When
    val fourth = api.put(teacher, path(posts.get(3)) + "/pin", 1, null);
    val pinDraft = api.put(teacher, path(draft) + "/pin", 1, null);
    val again = api.json(api.put(teacher, path(posts.get(0)) + "/pin", 2, null), 200);
    val unpinned = api.json(deleteIfMatch(teacher, path(posts.get(0)) + "/pin", 2), 200);
    val nowFits = api.put(teacher, path(posts.get(3)) + "/pin", 1, null);

    // Then
    assertEquals(409, fourth.statusCode());
    assertEquals("CLASS_POST_PIN_LIMIT", code(fourth));
    assertEquals(409, pinDraft.statusCode());
    assertEquals("CLASS_POST_NOT_PUBLISHED", code(pinDraft));
    assertEquals(2, again.path("version").asLong());
    assertFalse(unpinned.path("pinned").asBoolean());
    assertEquals(200, nowFits.statusCode(), nowFits.body());
  }

  @Test
  void twoPinsAtOnceNeverPassTheLimit() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp ghim cùng lúc");
    val posts = new ArrayList<JsonNode>();
    for (int i = 0; i < 6; i++) {
      posts.add(write(teacher, created, "p" + i, true));
    }
    api.json(api.put(teacher, path(posts.get(0)) + "/pin", 1, null), 200);
    api.json(api.put(teacher, path(posts.get(1)) + "/pin", 1, null), 200);
    val start = new CountDownLatch(1);
    val statuses = new ArrayList<Integer>();

    // When
    try (val executor = Executors.newVirtualThreadPerTaskExecutor()) {
      final List<Future<Integer>> pins =
          posts.subList(2, 6).stream()
              .map(
                  target ->
                      executor.submit(
                          awaitThen(
                              start,
                              () -> api.put(teacher, path(target) + "/pin", 1, null).statusCode())))
              .toList();
      start.countDown();
      for (val pin : pins) {
        statuses.add(pin.get());
      }
    }

    // Then
    assertEquals(List.of(200, 409, 409, 409), statuses.stream().sorted().toList());
    assertEquals(
        3,
        jdbc.sql("SELECT count(*) FROM class_post WHERE class_id = :id AND pinned_at IS NOT NULL")
            .param("id", Long.valueOf(id(created)))
            .query(Long.class)
            .single());
  }

  @Test
  void aDeletedPostIsGoneAndItsHistoryHoldsNoText() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp xoá");
    val student = joined(teacher, created);
    val target = write(teacher, created, "Xoá tôi", false);
    api.json(api.postIfMatch(teacher, path(target) + "/publication", 1), 200);
    api.json(api.put(teacher, path(target), 2, content("Xoá tôi 2", "b")), 200);
    api.json(api.put(teacher, path(target) + "/pin", 3, null), 200);
    api.json(deleteIfMatch(teacher, path(target) + "/pin", 4), 200);

    // When
    val stale = deleteIfMatch(teacher, path(target), 1);
    val deleted = deleteIfMatch(teacher, path(target), 5);

    // Then
    assertEquals(412, stale.statusCode());
    assertEquals(204, deleted.statusCode());
    assertEquals(404, api.get(teacher, path(target)).statusCode());
    assertEquals(404, api.get(student, MY_POSTS + "/" + id(target)).statusCode());
    assertEquals(404, deleteIfMatch(teacher, path(target), 5).statusCode());
    assertEquals(
        List.of(
            "class_post.created",
            "class_post.published",
            "class_post.edited",
            "class_post.pinned",
            "class_post.unpinned",
            "class_post.deleted"),
        auditedActions(target));
  }

  @Test
  void anotherTeacherAStudentAndARemovedStudentCannotReachAPost() throws Exception {
    // Given
    val teacher = api.teacher();
    val other = api.teacher();
    val created = api.createClass(teacher, "Lớp riêng");
    val student = joined(teacher, created);
    val target = write(teacher, created, "Riêng", true);
    val mine = MY_POSTS + "/" + id(target);
    api.json(api.get(student, mine), 200);

    // When
    assertEquals(
        204, api.delete(teacher, classPath(created) + "/members/" + student.id()).statusCode());

    // Then
    assertEquals(404, api.get(student, mine).statusCode());
    assertEquals(404, api.get(student, myPostsOf(created)).statusCode());
    assertEquals(404, api.get(api.student(), mine).statusCode());
    assertEquals(404, api.get(other, path(target)).statusCode());
    assertEquals(404, api.get(other, classPath(created) + "/posts").statusCode());
    assertEquals(404, api.put(other, path(target), 1, content("t", "b")).statusCode());
    assertEquals(404, api.put(other, path(target) + "/pin", 1, null).statusCode());
    assertEquals(404, api.postIfMatch(other, path(target) + "/publication", 1).statusCode());
    assertEquals(404, deleteIfMatch(other, path(target), 1).statusCode());
    assertEquals(403, api.get(student, path(target)).statusCode());
    assertEquals(403, api.post(student, POSTS, post("t", "b", true, created)).statusCode());
    assertEquals(401, api.get(null, mine).statusCode());
  }

  @Test
  void anArchivedClassCanStillBeReadButNotChanged() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp đóng");
    val student = joined(teacher, created);
    val published = write(teacher, created, "p", true);
    val draft = write(teacher, created, "d", false);
    api.json(api.postIfMatch(teacher, classPath(created) + "/archive", 1), 200);

    // When
    final List<HttpResponse<String>> refused =
        List.of(
            api.post(teacher, POSTS, post("t", "b", true, created)),
            api.put(teacher, path(published), 1, content("t", "b")),
            api.postIfMatch(teacher, path(draft) + "/publication", 1),
            api.put(teacher, path(published) + "/pin", 1, null),
            deleteIfMatch(teacher, path(published) + "/pin", 1),
            deleteIfMatch(teacher, path(published), 1));

    // Then
    for (val response : refused) {
      assertEquals(409, response.statusCode(), response.body());
      assertEquals("CLASS_ARCHIVED", code(response));
    }
    assertEquals(2, postsOf(teacher, created, "").size());
    assertEquals(1, api.json(api.get(student, myPostsOf(created)), 200).path("items").size());
  }

  private List<String> auditedActions(final JsonNode post) {
    return jdbc.sql(
            """
            SELECT action FROM audit_event
             WHERE aggregate_type = 'ClassPost' AND aggregate_id = :id
             ORDER BY id
            """)
        .param("id", id(post))
        .query(String.class)
        .list();
  }

  private HttpResponse<String> send(final Person teacher, final Object body) {
    try {
      return api.post(teacher, POSTS, body);
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private Person joined(final Person teacher, final JsonNode teachingClass) throws Exception {
    val student = api.student();
    api.json(api.accept(student, api.inviteCode(teacher, teachingClass)), 200);
    return student;
  }

  private JsonNode write(
      final Person teacher, final JsonNode teachingClass, final String title, final boolean publish)
      throws Exception {
    return api.json(api.post(teacher, POSTS, post(title, "b", publish, teachingClass)), 201).get(0);
  }

  private JsonNode postsOf(
      final Person teacher, final JsonNode teachingClass, final String queryString)
      throws Exception {
    return api.json(api.get(teacher, classPath(teachingClass) + "/posts" + queryString), 200)
        .path("items");
  }

  /** Reads a list one post a page, following the cursors. */
  private List<String> paged(final Person person, final String listPath) throws Exception {
    val titles = new ArrayList<String>();
    String query = "?first=1";
    while (query != null) {
      val page = api.json(api.get(person, listPath + query), 200);
      titles.addAll(titles(page.path("items")));
      query =
          page.path("hasNext").asBoolean()
              ? "?first=1&after=" + page.path("nextCursor").asString()
              : null;
    }
    return titles;
  }

  private HttpResponse<String> deleteIfMatch(
      final Person person, final String path, final long version) throws Exception {
    return http.request(
        port, "DELETE", path, person.token(), null, Map.of("If-Match", "\"" + version + "\""));
  }

  private String code(final HttpResponse<String> response) {
    return json.readTree(response.body()).path("code").asString();
  }

  private List<InboxDeliveryRequestedV1> noticesFor(final JsonNode teachingClass) {
    return jdbc
        .sql(
            """
            SELECT o.payload::text FROM outbox_event o
              JOIN class_post p ON CAST(p.id AS text) = o.aggregate_id
             WHERE o.event_type = :type AND o.aggregate_type = 'ClassPost'
               AND p.class_id = :classId
            """)
        .param("type", InboxDeliveryRequestedV1.EVENT_TYPE)
        .param("classId", Long.valueOf(id(teachingClass)))
        .query(String.class)
        .list()
        .stream()
        .map(payload -> json.readValue(payload, InboxDeliveryRequestedV1.class))
        .toList();
  }

  private long itemsOf(final Long recipientId) {
    return jdbc.sql(
            """
            SELECT count(*) FROM inbox_item
             WHERE recipient_id = :recipient AND kind = 'CLASS_POST'
               AND target_type = 'CLASS_POST'
            """)
        .param("recipient", recipientId)
        .query(Long.class)
        .single();
  }

  private OutboundEvent event(final InboxDeliveryRequestedV1 notice) {
    val eventId = UuidV7.next();
    val envelope =
        new EventEnvelope(
            eventId,
            InboxDeliveryRequestedV1.EVENT_TYPE,
            InboxDeliveryRequestedV1.EVENT_VERSION,
            "ClassPost",
            notice.targetId(),
            null,
            notice.occurredAt(),
            "test",
            "test-" + eventId,
            null,
            null,
            json.valueToTree(notice));
    return new OutboundEvent(
        eventId,
        InboxDeliveryRequestedV1.EVENT_TYPE,
        notice.targetId(),
        json.writeValueAsBytes(envelope),
        Map.of());
  }

  private static <T> Callable<T> awaitThen(final CountDownLatch start, final Callable<T> call) {
    return () -> {
      start.await();
      return call.call();
    };
  }

  private static Map<String, Object> post(
      final String title,
      final String body,
      final boolean publish,
      final JsonNode... teachingClasses) {
    val classIds = new ArrayList<String>();
    for (val teachingClass : teachingClasses) {
      classIds.add(id(teachingClass));
    }
    return Map.of("classIds", classIds, "title", title, "body", body, "publish", publish);
  }

  private static Map<String, Object> content(final String title, final String body) {
    return Map.of("title", title, "body", body);
  }

  private static List<String> titles(final JsonNode items) {
    val titles = new ArrayList<String>();
    items.forEach(item -> titles.add(item.path("title").asString()));
    return titles;
  }

  private static String myPostsOf(final JsonNode teachingClass) {
    return MY_CLASSES + "/" + teachingClass.path("id").asString() + "/posts";
  }

  private static String path(final JsonNode post) {
    return POSTS + "/" + id(post);
  }

  private static String id(final JsonNode node) {
    return node.path("id").asString();
  }
}
