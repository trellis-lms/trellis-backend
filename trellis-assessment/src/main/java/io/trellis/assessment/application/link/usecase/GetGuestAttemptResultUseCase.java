package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A guest's result, with the parts a student would see. */
@Service
@RequiredArgsConstructor
public class GetGuestAttemptResultUseCase {
  private final GuestSeats seats;
  private final PaperAccess paperAccess;
  private final SeatPapers papers;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional
  @Observed(name = "guest-attempt.result")
  public AttemptResultView execute(
      final RequestContext ctx,
      final String code,
      @Sensitive final String key,
      final String attemptId) {
    final Guest guest = seats.require(code, key);
    final PaperAccess.OwnAttempt own =
        paperAccess.requireOwn(guest.taker(), attemptId, AssessmentErrors::examLinkNotFound);
    return papers.result(ctx, own);
  }
}
