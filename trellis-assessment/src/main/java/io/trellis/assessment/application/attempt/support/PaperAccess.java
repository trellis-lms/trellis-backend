package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Who may reach a paper: the student who sits it, while the round is still theirs to see. Before a
 * result is released they get the questions and their own answers, never a key, an explanation or a
 * score. Anyone else, another teacher included, is told it does not exist.
 */
@Service
@RequiredArgsConstructor
public class PaperAccess {
  private final AttemptRepository attemptRepository;
  private final StudentRounds studentRounds;

  /** The caller's own attempt, held until the transaction ends. */
  public OwnAttempt requireOwn(final RequestContext ctx, final String id) {
    final Long studentId = Caller.ownerId(ctx);
    final ExamAttempt attempt =
        Caller.parseId(id)
            .flatMap(attemptRepository::lockById)
            .filter(found -> found.studentId().equals(studentId))
            .orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    final StudentRounds.SeenRound seen =
        studentRounds
            .find(studentId, attempt.roundId())
            .orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    return new OwnAttempt(attempt, seen);
  }

  public record OwnAttempt(ExamAttempt attempt, StudentRounds.SeenRound seen) {}
}
