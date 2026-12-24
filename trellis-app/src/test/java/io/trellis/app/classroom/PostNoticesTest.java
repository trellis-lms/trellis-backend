package io.trellis.app.classroom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.application.classpost.support.PostNotices;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.context.RequestContext;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/** A class larger than one inbox event is told in several, each student once. */
class PostNoticesTest {
  @Test
  void aLargeClassIsSplitIntoSeveralEventsWithOneDedupeKey() {
    // Given
    val outboxWriter = Mockito.mock(OutboxWriter.class);
    val now = Instant.parse("2026-01-02T03:04:05Z");
    val post =
        new ClassPost(7L, 1L, 2L, "t", "b", ClassPostState.PUBLISHED, null, now, null, 1, now, now);
    val students = LongStream.rangeClosed(1, 1001).boxed().toList();

    // When
    new PostNotices(outboxWriter)
        .published(Mockito.mock(RequestContext.class), post, "c", students);

    // Then
    val messages = ArgumentCaptor.forClass(OutboxMessage.class);
    Mockito.verify(outboxWriter, Mockito.times(3)).append(Mockito.any(), messages.capture());
    final List<String> told = new ArrayList<>();
    for (val message : messages.getAllValues()) {
      val notice = (InboxDeliveryRequestedV1) message.payload();
      assertEquals("7", notice.dedupeKey());
      told.addAll(notice.recipientIds());
    }
    assertEquals(students.stream().map(String::valueOf).toList(), told);
  }
}
