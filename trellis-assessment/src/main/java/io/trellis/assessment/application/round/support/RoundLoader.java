package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Finds the caller's own round. Another teacher's round and a missing one answer the same 404. */
@Service
@RequiredArgsConstructor
public class RoundLoader {
  private final RoundRepository roundRepository;

  public ExamRound requireOwned(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, roundRepository::findById);
  }

  public ExamRound requireOwnedForUpdate(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, roundRepository::lockById);
  }

  private static ExamRound requireOwned(
      final RequestContext ctx, final String id, final Function<Long, Optional<ExamRound>> loader) {
    final Long ownerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(loader)
        .filter(round -> round.isOwnedBy(ownerId))
        .orElseThrow(() -> AssessmentErrors.roundNotFound(id));
  }
}
