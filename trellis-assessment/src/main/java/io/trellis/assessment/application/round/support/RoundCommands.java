package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The way into every command on a round: its owner, under its row lock, at the version read. */
@Service
@RequiredArgsConstructor
public class RoundCommands {
  private final RoundLoader loader;

  public ExamRound requireCurrent(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    if (round.version() != expectedVersion) {
      throw AssessmentErrors.versionMismatch(id, round.version(), expectedVersion);
    }
    return round;
  }
}
