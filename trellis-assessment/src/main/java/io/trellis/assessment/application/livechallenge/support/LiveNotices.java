package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.context.RequestContext;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Tells the class a challenge is open, through the outbox in the creating transaction. The room id
 * is the dedupe key. A large class is split into several events.
 */
@Service
@RequiredArgsConstructor
public class LiveNotices {
  static final int MAX_RECIPIENTS = 500;

  private final OutboxWriter outboxWriter;

  public void opened(
      final RequestContext ctx,
      final LiveChallenge room,
      final String examTitle,
      final String className,
      final List<Long> studentIds) {
    final String id = room.id().toString();
    for (int from = 0; from < studentIds.size(); from += MAX_RECIPIENTS) {
      final List<String> batch =
          studentIds.subList(from, Math.min(from + MAX_RECIPIENTS, studentIds.size())).stream()
              .map(String::valueOf)
              .toList();
      final InboxDeliveryRequestedV1 notice =
          new InboxDeliveryRequestedV1(
              InboxItemKind.LIVE_CHALLENGE_OPEN,
              batch,
              examTitle,
              className,
              null,
              InboxTargetType.LIVE_CHALLENGE,
              id,
              id,
              room.createdAt());
      outboxWriter.append(
          ctx,
          OutboxMessage.of(
                  InboxDeliveryRequestedV1.EVENT_TYPE, LiveChallenge.AGGREGATE_TYPE, id, notice)
              .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
    }
  }
}
