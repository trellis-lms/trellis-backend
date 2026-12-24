package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * A handed-in paper of one of the caller's rounds. Anyone else's, and one still being written, does
 * not exist. A paper past its time is handed in first.
 */
@Service
@RequiredArgsConstructor
public class TeacherPapers {
  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptSettling settling;

  public record TeacherPaper(ExamRound round, ExamAttempt attempt) {}

  public TeacherPaper require(final RequestContext ctx, final String id) {
    return require(ctx, id, roundRepository::findById);
  }

  /** Holds the round, then the attempt, until the transaction ends. */
  public TeacherPaper requireForUpdate(final RequestContext ctx, final String id) {
    return require(ctx, id, roundRepository::lockById);
  }

  private TeacherPaper require(
      final RequestContext ctx, final String id, final Function<Long, Optional<ExamRound>> loader) {
    final Long ownerId = Caller.ownerId(ctx);
    final Long attemptId =
        Caller.parseId(id).orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    final ExamRound round =
        attemptRepository
            .roundIdOf(attemptId)
            .flatMap(loader)
            .filter(found -> found.isOwnedBy(ownerId))
            .orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    final ExamAttempt attempt =
        attemptRepository
            .lockById(attemptId)
            .map(found -> settling.settle(ctx, round, found))
            .filter(found -> !found.running())
            .orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    return new TeacherPaper(round, attempt);
  }
}
