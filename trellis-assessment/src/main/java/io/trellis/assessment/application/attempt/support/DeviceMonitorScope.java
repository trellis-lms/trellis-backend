package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Which rounds the caller may watch. */
@Component
@RequiredArgsConstructor
public class DeviceMonitorScope {
  private static final PermissionRequirement EVERY_ROUND =
      PermissionRequirement.anyOf(AssessmentPermissions.EXAM_DEVICE_READ);

  private final AuthorizationService authorization;
  private final RoundRepository roundRepository;

  /**
   * The teacher whose rounds are shown, or null for every round. Asking a teacher for a round that
   * is not theirs reads as not found.
   *
   * @param roundId the wire id of the round filter, or null
   */
  public Long ownerOnly(final RequestContext ctx, final String roundId) {
    if (authorization.decide(ctx, EVERY_ROUND, ResourceScope.global()).allowed()) {
      return null;
    }
    final Long ownerId = Caller.ownerId(ctx);
    if (roundId != null
        && Caller.parseId(roundId)
            .flatMap(roundRepository::findById)
            .filter(round -> round.isOwnedBy(ownerId))
            .isEmpty()) {
      throw AssessmentErrors.roundNotFound(roundId);
    }
    return ownerId;
  }
}
