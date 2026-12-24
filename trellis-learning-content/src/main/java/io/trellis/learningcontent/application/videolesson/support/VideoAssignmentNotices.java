package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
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
 * Tells students that an assignment opened, once: the notices go to the outbox and the assignment
 * is marked opened in the caller's transaction, which must hold the row (new or locked), so
 * assigning and the schedule cannot both send. A large audience is split into several events.
 */
@Service
@RequiredArgsConstructor
public class VideoAssignmentNotices {
  static final int MAX_RECIPIENTS = 500;
  private static final int MAX_LINE = 200;
  // Exam rounds use the bare round id for the same kind of notice.
  private static final String DEDUPE_PREFIX = "video-assignment-";
  private static final String REMINDER_DEDUPE_PREFIX = "video-assignment-reminder-";

  private final OutboxWriter outboxWriter;
  private final AssignmentRoster roster;
  private final VideoAssignmentRepository assignmentRepository;

  public void open(final RequestContext ctx, final VideoAssignment assignment, final Instant now) {
    assignmentRepository.markOpened(assignment.id(), now);
    final List<String> recipients =
        roster.studentsOf(List.of(assignment), now).get(assignment.id()).stream()
            .filter(student -> !student.formerMember())
            .map(AssignedStudent::studentId)
            .map(String::valueOf)
            .toList();
    send(
        ctx,
        assignment,
        InboxItemKind.ROUND_OPENED,
        recipients,
        null,
        DEDUPE_PREFIX + assignment.id(),
        now);
  }

  /**
   * @param studentIds those the teacher chose
   */
  public void reminded(
      final RequestContext ctx,
      final VideoAssignment assignment,
      final List<Long> studentIds,
      final String text,
      final long reminderId,
      final Instant now) {
    send(
        ctx,
        assignment,
        InboxItemKind.REMINDER,
        studentIds.stream().map(String::valueOf).toList(),
        text,
        REMINDER_DEDUPE_PREFIX + reminderId,
        now);
  }

  private void send(
      final RequestContext ctx,
      final VideoAssignment assignment,
      final InboxItemKind kind,
      final List<String> recipients,
      final String note,
      final String dedupeKey,
      final Instant now) {
    if (recipients.isEmpty()) {
      return;
    }
    final VideoAssignmentHeading heading =
        assignmentRepository.headingsOf(List.of(assignment.id())).get(assignment.id());
    for (int from = 0; from < recipients.size(); from += MAX_RECIPIENTS) {
      final InboxDeliveryRequestedV1 notice =
          new InboxDeliveryRequestedV1(
              kind,
              recipients.subList(from, Math.min(from + MAX_RECIPIENTS, recipients.size())),
              cut(heading.title()),
              heading.channelName().isBlank() ? null : cut(heading.channelName()),
              note,
              InboxTargetType.VIDEO_ASSIGNMENT,
              assignment.id().toString(),
              dedupeKey,
              now);
      outboxWriter.append(
          ctx,
          OutboxMessage.of(
                  InboxDeliveryRequestedV1.EVENT_TYPE,
                  VideoAssignment.AGGREGATE_TYPE,
                  assignment.id().toString(),
                  notice)
              .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
    }
  }

  private static String cut(final String text) {
    if (text.length() <= MAX_LINE) {
      return text;
    }
    // Never half of a surrogate pair.
    final int end = Character.isHighSurrogate(text.charAt(MAX_LINE - 1)) ? MAX_LINE - 1 : MAX_LINE;
    return text.substring(0, end);
  }
}
