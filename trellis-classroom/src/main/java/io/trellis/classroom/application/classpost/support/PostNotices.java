package io.trellis.classroom.application.classpost.support;

import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.context.RequestContext;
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
 * Tells the students of a class about a published post, through the outbox in the publishing
 * transaction. The post id is the dedupe key: a student is told once. A large class is split into
 * several events.
 */
@Service
@RequiredArgsConstructor
public class PostNotices {
  static final int MAX_RECIPIENTS = 500;

  private final OutboxWriter outboxWriter;

  public void published(
      final RequestContext ctx,
      final ClassPost post,
      final String className,
      final List<Long> studentIds) {
    final String id = post.id().toString();
    final Instant publishedAt = post.publishedAt();
    for (int from = 0; from < studentIds.size(); from += MAX_RECIPIENTS) {
      final List<String> batch =
          studentIds.subList(from, Math.min(from + MAX_RECIPIENTS, studentIds.size())).stream()
              .map(String::valueOf)
              .toList();
      final InboxDeliveryRequestedV1 notice =
          new InboxDeliveryRequestedV1(
              InboxItemKind.CLASS_POST,
              batch,
              post.title(),
              className,
              null,
              InboxTargetType.CLASS_POST,
              id,
              id,
              publishedAt);
      outboxWriter.append(
          ctx,
          OutboxMessage.of(
                  InboxDeliveryRequestedV1.EVENT_TYPE, ClassPost.AGGREGATE_TYPE, id, notice)
              .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
    }
  }
}
