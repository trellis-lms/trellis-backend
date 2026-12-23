package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads an exam the caller owns, or reports it missing. When sharing arrives (grants on the {@code
 * question-set} scope) this is the one place that changes.
 */
@Service
@RequiredArgsConstructor
public class QuestionSetLoader {

  private final QuestionSetRepository questionSetRepository;

  public QuestionSet requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(questionSetRepository::findById)
        .filter(questionSet -> questionSet.ownerId().equals(ownerId))
        .orElseThrow(() -> AssessmentErrors.questionSetNotFound(id));
  }
}
