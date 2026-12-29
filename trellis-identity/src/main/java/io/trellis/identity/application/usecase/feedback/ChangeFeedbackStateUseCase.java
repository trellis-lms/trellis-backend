package io.trellis.identity.application.usecase.feedback;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.mapper.FeedbackMapper;
import io.trellis.identity.application.port.FeedbackQueries;
import io.trellis.identity.application.port.FeedbackRepository;
import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.domain.feedback.FeedbackState;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Marks feedback as new, seen or done, refusing if it moved since the administrator read it. */
@Service
@RequiredArgsConstructor
public class ChangeFeedbackStateUseCase {
  private final FeedbackRepository repository;
  private final FeedbackQueries queries;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.FEEDBACK_MANAGE)
  @Transactional
  @Audited(
      action = IdentityAuditActions.FEEDBACK_STATE_CHANGED,
      aggregateType = IdentityAuditActions.FEEDBACK_AGGREGATE_TYPE,
      aggregateId = "#id")
  @Observed(name = "identity.feedback.change-state")
  public AdminFeedback execute(
      final RequestContext ctx,
      final long id,
      final long expectedVersion,
      final FeedbackState state) {
    final AdminFeedback current =
        queries
            .find(id)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.FEEDBACK_NOT_FOUND));
    if (current.version() != expectedVersion) {
      throw IdentityErrors.feedbackVersionMismatch();
    }
    final Instant now = ctx.requestTime();

    repository.changeState(id, state, expectedVersion, now);

    return FeedbackMapper.toChangedFeedback(current, state, now);
  }
}
