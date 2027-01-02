package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.MockExamMarking;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Closes mock exams. The caller holds the set's lock, which keeps one exam from closing twice.
 * Handing one in also counts as a practice of the set; only what was marked has an outcome, so
 * essays count for the streak but never reach the mistakes notebook.
 */
@Component
@RequiredArgsConstructor
public class MockExamSubmitter {
  private static final String RUN_ID_PREFIX = "mock-";

  private final MockExamRepository exams;
  private final PracticeRunRecorder recorder;

  /** {@code exam} is open; a hand-in past the deadline is dated at it. */
  public MockExam submit(
      final RequestContext ctx, final PracticeSet set, final MockExam exam, final Instant now) {
    final Instant at =
        exam.deadlineAt() != null && now.isAfter(exam.deadlineAt()) ? exam.deadlineAt() : now;
    final MockExam closed =
        exam.handedIn(
            at.truncatedTo(ChronoUnit.MICROS),
            MockExamMarking.score(exam.questions(), exam.answers()));
    exams.save(closed);
    record(ctx, set, closed);
    return closed;
  }

  /** Closes every exam of the set whose time ran out, so no reader sees one still open. */
  public void submitExpired(final RequestContext ctx, final PracticeSet set, final Instant now) {
    exams.expired(set.id(), now.minus(MockExam.GRACE)).forEach(exam -> submit(ctx, set, exam, now));
  }

  private void record(final RequestContext ctx, final PracticeSet set, final MockExam exam) {
    final Set<String> stillAsked =
        set.questions().items().stream().map(PracticeQuestion::id).collect(Collectors.toSet());
    final Map<String, MockAnswer> answers = MockExamMarking.byQuestion(exam.answers());
    final List<PracticeRunAnswer> marked =
        exam.questions().stream()
            .filter(question -> stillAsked.contains(question.id()))
            .flatMap(
                question -> {
                  final MockMark mark = MockExamMarking.mark(question, answers.get(question.id()));
                  return mark == MockMark.SELF_CHECK
                      ? Stream.empty()
                      : Stream.of(
                          new PracticeRunAnswer(
                              question.id(),
                              null,
                              List.of(),
                              null,
                              mark,
                              mark == MockMark.CORRECT));
                })
            .toList();
    recorder.record(
        ctx,
        set,
        new PracticeRun(
            null,
            set.id(),
            set.learnerId(),
            RUN_ID_PREFIX + exam.id(),
            null,
            marked,
            exam.submittedAt(),
            exam.submittedAt()));
  }
}
