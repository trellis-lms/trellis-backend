package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.error.AssessmentErrorCode;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.round.validation.RoundCandidate;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.ValidationPipeline;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Checks a round's settings against the revision it pins. A broken limit answers 422 under the
 * round's own code, with every violation.
 */
@Service
@RequiredArgsConstructor
public class RoundChecks {
  private final QuestionSetRepository examRepository;
  private final ValidationPipeline<RoundCandidate> validationPipeline;

  public void require(
      final RequestContext ctx,
      final Long questionSetId,
      final int revision,
      final RoundSettings settings) {
    final RoundCandidate candidate =
        new RoundCandidate(
            settings,
            examRepository.findRevision(questionSetId, revision).orElseThrow().totalPoints());
    try {
      validationPipeline.validate(ctx, candidate);
    } catch (final ValidationException invalid) {
      throw new ValidationException(AssessmentErrorCode.EXAM_ROUND_INVALID, invalid.violations());
    }
  }
}
