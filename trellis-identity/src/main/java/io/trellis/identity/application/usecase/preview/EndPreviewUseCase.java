package io.trellis.identity.application.usecase.preview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.support.PreviewCallers;
import io.trellis.identity.domain.preview.PreviewSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ends one of the caller's previews. Ending is idempotent: a preview that already ended or expired
 * is not an error, so a client can always leave. Another user's preview reads as 404.
 */
@Service
@RequiredArgsConstructor
public class EndPreviewUseCase {
  private final PreviewSessionRepository previewSessionRepository;

  @Transactional
  @Audited(
      action = IdentityAuditActions.PREVIEW_ENDED,
      aggregateType = IdentityAuditActions.PREVIEW_AGGREGATE_TYPE,
      aggregateId = "#id")
  @Observed(name = "identity.preview.end")
  public void execute(final RequestContext ctx, final long id) {
    final Long userId = PreviewCallers.userIdOf(ctx);
    final PreviewSession session =
        previewSessionRepository
            .findById(id)
            .filter(found -> found.isOwnedBy(userId))
            .orElseThrow(() -> new NotFoundException(IdentityMessages.PREVIEW_NOT_FOUND));

    final PreviewSession ended = session.end(ctx.requestTime());
    if (!ended.equals(session)) {
      previewSessionRepository.update(ended);
    }
  }
}
