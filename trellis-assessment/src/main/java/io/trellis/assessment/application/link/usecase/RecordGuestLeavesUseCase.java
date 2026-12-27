package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.AttemptLeaves;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.LeaveStateView;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.LeaveReport;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the leaves of a guest's paper. */
@Service
@RequiredArgsConstructor
public class RecordGuestLeavesUseCase {
  private final GuestSeats seats;
  private final PaperAccess paperAccess;
  private final AttemptLeaves attemptLeaves;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "guest-attempt.leave")
  public LeaveStateView execute(
      final RequestContext ctx,
      final String code,
      @Sensitive final String key,
      final String attemptId,
      final List<LeaveReport> leaves,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    final Guest guest = seats.require(code, key);
    final PaperAccess.OwnAttempt own =
        paperAccess.requireOwn(guest.taker(), attemptId, AssessmentErrors::examLinkNotFound);
    return attemptLeaves.record(ctx, own, leaves, client, deviceToken);
  }
}
