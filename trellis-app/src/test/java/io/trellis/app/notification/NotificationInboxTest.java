package io.trellis.app.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.id.UuidV7;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.envelope.EventEnvelope;
import io.trellis.platform.events.transport.EventTransport;
import io.trellis.platform.events.transport.OutboundEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The notification inbox against real HTTP and PostgreSQL. Events go straight to the in-memory
 * broker, which delivers on one thread in order: once a later event has arrived, every earlier one
 * has been handled.
 */
@SecurityTestContext
@RequiredArgsConstructor
class NotificationInboxTest {
  private static final Duration WAIT = Duration.ofSeconds(15);
  private static final String INBOX = "/api/notification-inbox";
  private static final String ITEMS = INBOX + "/items";
  private static final String UNREAD_COUNT = INBOX + "/unread-count";
  private static final String LEARNER_ROLE = "learner";
  private static final String TEACHER_ROLE = "instructor";

  /** Recipients need no users row, so ids far above any sequence keep the tests independent. */
  private static final AtomicLong NEXT_RECIPIENT = new AtomicLong(9_000_000_000L);

  @LocalServerPort private int port;

  @Value("${trellis.notification-inbox.stream.max-per-user}")
  private int maxStreamsPerUser;

  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final EventTransport transport;
  private final JsonMapper json;
  private final JdbcClient jdbc;

  @Test
  void deliveringTheSameFactAgainAddsNoSecondItem() {
    // Given
    val first = NEXT_RECIPIENT.incrementAndGet();
    val second = NEXT_RECIPIENT.incrementAndGet();
    val delivery = delivery("invite-" + UUID.randomUUID(), first, second);
    val event = event(delivery);

    // When: the event is redelivered, then the producer sends the same fact as a new event
    send(event);
    send(event);
    send(event(delivery));
    deliver(delivery("marker-" + UUID.randomUUID(), NEXT_RECIPIENT.incrementAndGet()));

    // Then
    assertEquals(1, storedItems(first));
    assertEquals(1, storedItems(second));
  }

  @Test
  void aLearnerAndATeacherEachReadOnlyTheirOwnItems() throws Exception {
    // Given
    val learner = person(LEARNER_ROLE);
    val teacher = person(TEACHER_ROLE);
    deliver(delivery("round-" + UUID.randomUUID(), learner.id()));
    deliver(delivery("join-" + UUID.randomUUID(), teacher.id()));

    // When & Then
    for (val person : List.of(learner, teacher)) {
      val items = get(person, ITEMS).path("items");
      assertEquals(1, items.size());
      assertEquals(itemIdOf(person.id()), items.path(0).path("id").asString());
      assertEquals(1, get(person, UNREAD_COUNT).path("count").asInt());
    }
  }

  @Test
  void onePersonsReadMarksChangeOnlyTheirOwnItemsThatHadArrived() throws Exception {
    // Given
    val learner = person(LEARNER_ROLE);
    val other = person(LEARNER_ROLE);
    deliver(delivery("round-" + UUID.randomUUID(), learner.id()));
    deliver(delivery("round-" + UUID.randomUUID(), learner.id()));
    deliver(delivery("round-" + UUID.randomUUID(), other.id()));
    val learnerItem = get(learner, ITEMS).path("items").path(0).path("id").asString();

    // When
    val foreignMark = put(other, ITEMS + "/" + learnerItem + "/read", null);
    val ownMark = put(learner, ITEMS + "/" + learnerItem + "/read", null);
    val unreadAfterOneMark = unreadCount(learner);
    val loadedAt = get(learner, ITEMS).path("loadedAt").asString();
    deliver(delivery("round-" + UUID.randomUUID(), learner.id()));
    val markAll = put(learner, INBOX + "/read-until", Map.of("at", loadedAt));

    // Then
    assertEquals(404, foreignMark);
    assertEquals(204, ownMark);
    assertEquals(1, unreadAfterOneMark);
    assertEquals(204, markAll);
    assertEquals(1, unreadCount(learner));
    assertEquals(1, unreadCount(other));
  }

  @Test
  void aDeliverySignalsTheRecipientsOpenStreamAndNobodyElses() throws Exception {
    // Given
    val recipient = person(LEARNER_ROLE);
    val bystander = person(LEARNER_ROLE);
    try (val recipientStream = InboxStreamClient.open(port, recipient.token(), json);
        val bystanderStream = InboxStreamClient.open(port, bystander.token(), json)) {
      assertEquals(0, recipientStream.nextUnreadCount());
      assertEquals(0, bystanderStream.nextUnreadCount());

      // When
      deliver(delivery("round-" + UUID.randomUUID(), recipient.id()));

      // Then
      assertEquals(1, recipientStream.nextUnreadCount());
      // Had the first delivery reached the bystander too, this would still read 0.
      deliver(delivery("round-" + UUID.randomUUID(), bystander.id()));
      assertEquals(1, bystanderStream.nextUnreadCount());
    }
  }

  @Test
  void openingOneStreamOverTheLimitEndsOnlyTheOldest() throws Exception {
    // Given
    val person = person(LEARNER_ROLE);
    val streams = new ArrayList<InboxStreamClient>();
    try {
      for (int i = 0; i < maxStreamsPerUser; i++) {
        streams.add(openStream(person));
      }

      // When
      streams.add(openStream(person));

      // Then
      streams.getFirst().awaitEnd();
      deliver(delivery("round-" + UUID.randomUUID(), person.id()));
      for (val stream : streams.subList(1, streams.size())) {
        assertEquals(1, stream.nextUnreadCount());
      }
    } finally {
      for (val stream : streams) {
        stream.close();
      }
    }
  }

  /** Returns once the stream has sent its first count, so it is registered. */
  private InboxStreamClient openStream(final Person person) throws Exception {
    val stream = InboxStreamClient.open(port, person.token(), json);
    assertEquals(0, stream.nextUnreadCount());
    return stream;
  }

  /** A signed-in user holding one role. */
  private Person person(final String role) {
    val subject = UUID.randomUUID().toString();
    return new Person(identities.externalUser(subject), TestJwtIssuer.jwt(subject, role));
  }

  private JsonNode get(final Person person, final String path) throws Exception {
    return http.assertJsonBody(http.request(port, "GET", path, person.token(), null), 200);
  }

  private int put(final Person person, final String path, final Object body) throws Exception {
    return http.request(port, "PUT", path, person.token(), body).statusCode();
  }

  private int unreadCount(final Person person) throws Exception {
    return get(person, UNREAD_COUNT).path("count").asInt();
  }

  private String itemIdOf(final Long recipientId) {
    return jdbc.sql("SELECT id FROM inbox_item WHERE recipient_id = :recipient")
        .param("recipient", recipientId)
        .query(String.class)
        .single();
  }

  private InboxDeliveryRequestedV1 delivery(final String dedupeKey, final Long... recipientIds) {
    return new InboxDeliveryRequestedV1(
        InboxItemKind.STUDENT_JOINED,
        Arrays.stream(recipientIds).map(String::valueOf).toList(),
        "Sample student",
        "Sample class",
        null,
        InboxTargetType.CLASS,
        "1",
        dedupeKey,
        Instant.now());
  }

  /** Sends one delivery and waits until its first recipient has the item. */
  private void deliver(final InboxDeliveryRequestedV1 delivery) {
    val recipient = Long.parseLong(delivery.recipientIds().getFirst());
    val before = storedItems(recipient);
    send(event(delivery));
    Awaitility.await().atMost(WAIT).until(() -> storedItems(recipient) > before);
  }

  private OutboundEvent event(final InboxDeliveryRequestedV1 delivery) {
    val eventId = UuidV7.next();
    val envelope =
        new EventEnvelope(
            eventId,
            InboxDeliveryRequestedV1.EVENT_TYPE,
            InboxDeliveryRequestedV1.EVENT_VERSION,
            "Test",
            delivery.dedupeKey(),
            null,
            delivery.occurredAt(),
            "test",
            "test-" + eventId,
            null,
            null,
            json.valueToTree(delivery));

    return new OutboundEvent(
        eventId,
        InboxDeliveryRequestedV1.EVENT_TYPE,
        delivery.dedupeKey(),
        json.writeValueAsBytes(envelope),
        Map.of());
  }

  private void send(final OutboundEvent event) {
    transport.send(List.of(event), WAIT);
  }

  private record Person(Long id, String token) {}

  /** Delivery has no read of its own, so the stored rows are counted directly. */
  private long storedItems(final Long recipientId) {
    return jdbc.sql("SELECT count(*) FROM inbox_item WHERE recipient_id = :recipient")
        .param("recipient", recipientId)
        .query(Long.class)
        .single();
  }
}
