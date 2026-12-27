package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A guest's own paper. */
@Service
@RequiredArgsConstructor
public class GetGuestAttemptUseCase {
  private final GuestSeats seats;
  private final PaperAccess paperAccess;
  private final SeatPapers papers;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "guest-attempt.get")
  public AttemptView execute(
      final RequestContext ctx,
      final String code,
      @Sensitive final String key,
      final String attemptId,
      @Sensitive final String deviceToken) {
    final Guest guest = seats.require(code, key);
    final PaperAccess.OwnAttempt own =
        paperAccess.requireOwn(guest.taker(), attemptId, AssessmentErrors::examLinkNotFound);
    return papers.read(ctx, own, deviceToken);
  }
}
