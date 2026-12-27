package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Hands a guest's paper in. */
@Service
@RequiredArgsConstructor
public class HandInGuestAttemptUseCase {
  private final GuestSeats seats;
  private final PaperAccess paperAccess;
  private final SeatPapers papers;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "guest-attempt.hand-in")
  public AttemptReceiptView execute(
      final RequestContext ctx,
      final String code,
      @Sensitive final String key,
      final String attemptId,
      final List<AnswerChange> answers,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    final Guest guest = seats.require(code, key);
    final PaperAccess.OwnAttempt own =
        paperAccess.requireOwn(guest.taker(), attemptId, AssessmentErrors::examLinkNotFound);
    return papers.handIn(ctx, own, answers, client, deviceToken);
  }
}
