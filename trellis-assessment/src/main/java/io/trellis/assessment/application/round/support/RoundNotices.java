package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Tells students about a round, and its teacher about a paper, through the outbox, in the
 * transaction that causes it, so opening by hand and by the schedule cannot both send. A large
 * audience is split into several events.
 */
@Service
@RequiredArgsConstructor
public class RoundNotices {
  static final int MAX_RECIPIENTS = 500;

  private final OutboxWriter outboxWriter;
  private final RoundQueries roundQueries;
  private final RoundRoster roster;
  private final RoundClock clock;

  /** The round id is the dedupe key: a student is told once that it opened. */
  public void opened(final RequestContext ctx, final ExamRound round) {
    send(
        ctx,
        round,
        InboxItemKind.ROUND_OPENED,
        roster.eligibleStudentsOf(round),
        null,
        round.id().toString());
  }

  public void reminded(
      final RequestContext ctx,
      final ExamRound round,
      final Collection<Long> studentIds,
      final String text,
      final String dedupeKey) {
    send(ctx, round, InboxItemKind.REMINDER, studentIds, text, dedupeKey);
  }

  /** A released paper; its student is told, a guest has no inbox. */
  public record ReleasedResult(Taker taker, Long attemptId, int gradeNumber) {}

  /** The attempt and grade are the dedupe key: a student is told once of each released score. */
  public void resultsReleased(
      final RequestContext ctx, final ExamRound round, final List<ReleasedResult> results) {
    final List<ReleasedResult> told =
        results.stream().filter(result -> !result.taker().isGuest()).toList();
    if (told.isEmpty()) {
      return;
    }
    final String exam = roundQueries.examsOf(List.of(round.id())).get(round.id()).title();
    final Instant now = clock.now();
    for (final ReleasedResult result : told) {
      final String id = result.attemptId().toString();
      final InboxDeliveryRequestedV1 notice =
          new InboxDeliveryRequestedV1(
              InboxItemKind.RESULT_RELEASED,
              List.of(result.taker().studentIdText()),
              round.settings().name(),
              exam,
              null,
              InboxTargetType.EXAM_ATTEMPT,
              id,
              id + ":" + result.gradeNumber(),
              now);
      outboxWriter.append(
          ctx,
          OutboxMessage.of(
                  InboxDeliveryRequestedV1.EVENT_TYPE, ExamAttempt.AGGREGATE_TYPE, id, notice)
              .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
    }
  }

  /**
   * Tells the teacher a paper waits for them. The attempt id is the dedupe key: once per paper,
   * however often it is sent.
   *
   * @param studentName the alias or name; without one the round names the item, because a notice
   *     must have a subject
   */
  public void handedIn(
      final RequestContext ctx,
      final ExamRound round,
      final ExamAttempt attempt,
      final String studentName) {
    final String id = attempt.id().toString();
    final String subject =
        studentName == null || studentName.isBlank() ? round.settings().name() : studentName;
    final InboxDeliveryRequestedV1 notice =
        new InboxDeliveryRequestedV1(
            InboxItemKind.HAND_IN,
            List.of(round.ownerId().toString()),
            subject,
            round.settings().name(),
            null,
            InboxTargetType.EXAM_ATTEMPT,
            id,
            id,
            clock.now());
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                InboxDeliveryRequestedV1.EVENT_TYPE, ExamAttempt.AGGREGATE_TYPE, id, notice)
            .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
  }

  private void send(
      final RequestContext ctx,
      final ExamRound round,
      final InboxItemKind kind,
      final Collection<Long> studentIds,
      final String note,
      final String dedupeKey) {
    final List<String> recipients = studentIds.stream().map(String::valueOf).toList();
    if (recipients.isEmpty()) {
      return;
    }
    final String exam = roundQueries.examsOf(List.of(round.id())).get(round.id()).title();
    final Instant now = clock.now();
    final Map<Integer, List<String>> batches =
        IntStream.range(0, recipients.size())
            .boxed()
            .collect(
                Collectors.groupingBy(
                    index -> index / MAX_RECIPIENTS,
                    Collectors.mapping(recipients::get, Collectors.toList())));
    for (final List<String> batch : batches.values()) {
      final InboxDeliveryRequestedV1 notice =
          new InboxDeliveryRequestedV1(
              kind,
              batch,
              round.settings().name(),
              exam,
              note,
              InboxTargetType.EXAM_ROUND,
              round.id().toString(),
              dedupeKey,
              now);
      outboxWriter.append(
          ctx,
          OutboxMessage.of(
                  InboxDeliveryRequestedV1.EVENT_TYPE,
                  ExamRound.AGGREGATE_TYPE,
                  round.id().toString(),
                  notice)
              .withVersion(InboxDeliveryRequestedV1.EVENT_VERSION));
    }
  }
}
