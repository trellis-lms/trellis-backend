package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassAudience;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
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
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Tells students about an assignment. Every notice goes to the outbox in the caller's transaction;
 * a large audience is split into several events. The opening is told once: the assignment is marked
 * opened in that transaction, which must hold the row (new or locked), so assigning and the
 * schedule cannot both send. The second line of a notice is the class the student got it through,
 * never the channel of the video.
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
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;

  public void open(final RequestContext ctx, final VideoAssignment assignment, final Instant now) {
    assignmentRepository.markOpened(assignment.id(), now);
    send(
        ctx,
        assignment,
        InboxItemKind.ROUND_OPENED,
        studentsOf(assignment, now),
        null,
        DEDUPE_PREFIX + assignment.id(),
        now);
  }

  /**
   * @param assignment with the new due date, so the students who have it now are told
   */
  public void dueChanged(
      final RequestContext ctx, final VideoAssignment assignment, final Instant now) {
    send(
        ctx,
        assignment,
        InboxItemKind.DUE_DATE_CHANGED,
        inActiveClasses(assignment, studentsOf(assignment, now)),
        null,
        DEDUPE_PREFIX + assignment.id() + "-due-" + assignment.version(),
        now);
  }

  /**
   * @param assignment as it was before the cancellation
   */
  public void cancelled(
      final RequestContext ctx, final VideoAssignment assignment, final Instant now) {
    send(
        ctx,
        assignment,
        InboxItemKind.ASSIGNMENT_CANCELLED,
        inActiveClasses(assignment, studentsOf(assignment, now)),
        null,
        DEDUPE_PREFIX + assignment.id() + "-cancelled",
        now);
  }

  /** Who has the assignment now: the students who see it, before its opening too. */
  private List<Long> studentsOf(final VideoAssignment assignment, final Instant now) {
    return roster.studentsOf(List.of(assignment), now).get(assignment.id()).stream()
        .filter(student -> !student.formerMember())
        .map(AssignedStudent::studentId)
        .toList();
  }

  /** An archived class hears of no later change, unless the student also has another one. */
  private List<Long> inActiveClasses(final VideoAssignment assignment, final List<Long> students) {
    final List<Long> active =
        classRoster.classes(assignment.classIds()).values().stream()
            .filter(head -> !head.archived())
            .map(ClassHead::classId)
            .toList();
    final Set<Long> members =
        classRoster.activeMembersOf(active).stream()
            .map(ClassMembership::studentId)
            .collect(Collectors.toSet());
    return students.stream().filter(members::contains).toList();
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
        studentIds,
        text,
        REMINDER_DEDUPE_PREFIX + reminderId,
        now);
  }

  private void send(
      final RequestContext ctx,
      final VideoAssignment assignment,
      final InboxItemKind kind,
      final List<Long> recipients,
      final String note,
      final String dedupeKey,
      final Instant now) {
    if (recipients.isEmpty()) {
      return;
    }
    final VideoAssignmentHeading heading =
        assignmentRepository.headingsOf(List.of(assignment.id())).get(assignment.id());
    for (final ClassAudience audience :
        classRoster.audiencesOf(recipients, assignment.classIds())) {
      final List<String> ids = audience.studentIds().stream().map(String::valueOf).toList();
      for (int from = 0; from < ids.size(); from += MAX_RECIPIENTS) {
        final InboxDeliveryRequestedV1 notice =
            new InboxDeliveryRequestedV1(
                kind,
                ids.subList(from, Math.min(from + MAX_RECIPIENTS, ids.size())),
                cut(heading.title()),
                audience.className(),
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
