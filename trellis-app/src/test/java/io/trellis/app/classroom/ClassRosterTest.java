package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.classPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.ClassArchiveBlockersProbe;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.id.UuidV7;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.envelope.EventEnvelope;
import io.trellis.platform.events.transport.EventTransport;
import io.trellis.platform.events.transport.OutboundEvent;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** What other modules see of classes: the roster api, the join notice and archive blockers. */
@SecurityTestContext
@RequiredArgsConstructor
class ClassRosterTest {
  private static final Duration WAIT = Duration.ofSeconds(15);

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final ClassRoster roster;
  private final ClassArchiveBlockersProbe blockers;
  private final EventTransport transport;
  private final JsonMapper json;
  private final JdbcClient jdbc;
  private ClassroomApi api;

  @BeforeEach
  void createDriver() {
    api = new ClassroomApi(http, identities, port);
  }

  @Test
  void otherModulesReadRostersOfManyClassesAtOnce() throws Exception {
    // Given
    val teacher = api.teacher();
    val first = api.createClass(teacher, "Lớp A");
    val second = api.createClass(teacher, "Lớp B");
    val student = api.student();
    val leaving = api.student();
    api.json(api.accept(student, api.inviteCode(teacher, first)), 200);
    api.json(api.accept(student, api.inviteCode(teacher, second)), 200);
    api.json(api.accept(leaving, api.inviteCode(teacher, first)), 200);
    assertEquals(
        204, api.delete(teacher, classPath(first) + "/members/" + leaving.id()).statusCode());
    api.postIfMatch(teacher, classPath(second) + "/archive", second.path("version").asLong());
    val ids = List.of(idOf(first), idOf(second));

    // When
    val members = roster.activeMembersOf(ids);
    val classesOfStudent = roster.activeClassesOf(List.of(student.id(), leaving.id()));
    val heads = roster.classes(List.of(idOf(first), idOf(second), Long.MAX_VALUE));

    // Then
    assertEquals(
        List.of(student.id(), student.id()),
        members.stream().map(ClassMembership::studentId).toList());
    assertEquals(ids, classesOfStudent.stream().map(ClassMembership::classId).sorted().toList());
    assertEquals(2, heads.size());
    assertFalse(heads.get(idOf(first)).archived());
    assertTrue(heads.get(idOf(second)).archived());
    assertEquals(teacher.id(), heads.get(idOf(first)).ownerId());
    assertTrue(roster.activeMembersOf(List.of()).isEmpty());
  }

  @Test
  void theTeacherGetsOneNoticeEvenWhenItIsDeliveredTwice() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp thông báo");
    val student = api.student();
    val code = api.inviteCode(teacher, created);
    api.json(api.accept(student, code), 200);
    api.json(api.accept(student, code), 200);
    val notices = noticesOf(created);
    assertEquals(1, notices.size());
    val notice = json.treeToValue(notices.getFirst(), InboxDeliveryRequestedV1.class);

    // When
    val event = event(notice);
    transport.send(List.of(event), WAIT);
    transport.send(List.of(event), WAIT);
    transport.send(List.of(event(notice)), WAIT);

    // Then
    Awaitility.await().atMost(WAIT).until(() -> itemsOf(teacher.id()) > 0);
    Awaitility.await()
        .during(Duration.ofSeconds(1))
        .atMost(WAIT)
        .until(() -> itemsOf(teacher.id()) == 1);
    assertEquals(List.of(teacher.id().toString()), notice.recipientIds());
    assertEquals("Lớp thông báo", notice.context());
    assertEquals(created.path("id").asString(), notice.targetId());
  }

  @Test
  void openWorkRefusesTheArchiveAndLeavesTheCodes() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp có bài");
    api.inviteCode(teacher, created);
    blockers.block(idOf(created), new ClassArchiveBlocker("EXAM_ROUND", "Đợt thi giữa kỳ", "77"));

    // When
    final JsonNode refused;
    try {
      refused =
          api.json(
              api.postIfMatch(
                  teacher, classPath(created) + "/archive", created.path("version").asLong()),
              409);
    } finally {
      blockers.clear(idOf(created));
    }

    // Then
    assertEquals("CLASS_ARCHIVE_BLOCKED", refused.path("code").asString());
    assertEquals("Đợt thi giữa kỳ", refused.path("blockers").get(0).path("name").asString());
    val invites = api.json(api.get(teacher, classPath(created) + "/invites"), 200).path("items");
    assertEquals("PENDING", invites.get(0).path("status").asString());
    val detail = api.json(api.get(teacher, classPath(created)), 200);
    assertFalse(detail.path("archived").asBoolean());
  }

  private static Long idOf(final JsonNode teachingClass) {
    return Long.valueOf(teachingClass.path("id").asString());
  }

  private List<JsonNode> noticesOf(final JsonNode teachingClass) {
    return jdbc
        .sql(
            """
            SELECT payload::text FROM outbox_event
             WHERE event_type = :type AND aggregate_type = :aggregate AND aggregate_id = :id
            """)
        .param("type", InboxDeliveryRequestedV1.EVENT_TYPE)
        // Rounds and attempts count their ids apart, so a number alone can name one of them too.
        .param("aggregate", "TeachingClass")
        .param("id", teachingClass.path("id").asString())
        .query(String.class)
        .list()
        .stream()
        .map(json::readTree)
        .toList();
  }

  private long itemsOf(final Long recipientId) {
    return jdbc.sql("SELECT count(*) FROM inbox_item WHERE recipient_id = :recipient")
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
            "TeachingClass",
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
}
