package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The caller's own sets. Anyone else's set is answered like a set that does not exist. */
@Component
@RequiredArgsConstructor
public class PracticeSets {
  private final PracticeSetRepository sets;

  public PracticeSet requireOwned(final RequestContext ctx, final String id) {
    final Long learnerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(setId -> sets.findOwned(setId, learnerId))
        .orElseThrow(() -> AssessmentErrors.practiceSetNotFound(id));
  }

  /** {@link #requireOwned} holding the set until the transaction ends. */
  public PracticeSet lockOwned(final RequestContext ctx, final String id) {
    final Long learnerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(setId -> sets.lockOwned(setId, learnerId))
        .orElseThrow(() -> AssessmentErrors.practiceSetNotFound(id));
  }
}
