package io.trellis.classroom.application.teachingclass.support;

import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Tells the teacher that a student joined, through the outbox in the joining transaction. The
 * invite id is the dedupe key: one code admits one student once, so a redelivered event or a retry
 * adds no second inbox item.
 */
@Service
@RequiredArgsConstructor
public class JoinNotices {
  private final OutboxWriter outboxWriter;
  private final UserDisplayNames displayNames;

  public void studentJoined(
      final RequestContext ctx,
      final TeachingClass teachingClass,
      final ClassInvite invite,
      final Long studentId,
      final Instant now) {
    final String studentName =
        displayNames.namesOf(List.of(studentId)).getOrDefault(studentId, ClassViews.UNKNOWN_NAME);
    final InboxDeliveryRequestedV1 notice =
        new InboxDeliveryRequestedV1(
            InboxItemKind.STUDENT_JOINED,
            List.of(teachingClass.ownerId().toString()),
            studentName,
            teachingClass.name(),
            null,
            InboxTargetType.CLASS,
            teachingClass.id().toString(),
            invite.id().toString(),
            now);
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                InboxDeliveryRequestedV1.EVENT_TYPE,
                TeachingClass.AGGREGATE_TYPE,
                teachingClass.id().toString(),
                notice)
            .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
  }
}
