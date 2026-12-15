package io.trellis.identity.application.usecase.preview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.PreviewProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.mapper.PreviewMapper;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.PreviewCallers;
import io.trellis.identity.application.support.PreviewScopes;
import io.trellis.identity.application.support.PreviewScopes.PreviewTarget;
import io.trellis.identity.application.view.PreviewView;
import io.trellis.identity.domain.preview.PreviewSession;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts, or reuses, a preview of one resource. The caller must hold the resource's preview
 * permission at exactly that resource: whoever lacks it, and a resource that does not exist, both
 * read as 404 so a preview cannot probe which resources exist. The check depends on the resource,
 * so it is an explicit call, not an annotation.
 */
@Service
@RequiredArgsConstructor
public class StartPreviewUseCase {
  private final PreviewScopes previewScopes;
  private final AuthorizationService authorizationService;
  private final PreviewSessionRepository previewSessionRepository;
  private final UserRepository userRepository;
  private final PreviewProperties previewProperties;

  @SecurityAudited(SecurityAction.PREVIEW_START)
  @Audited(
      action = IdentityAuditActions.PREVIEW_STARTED,
      aggregateType = IdentityAuditActions.PREVIEW_AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Transactional
  @Observed(name = "identity.preview.start")
  public PreviewView execute(
      final RequestContext ctx,
      final PreviewAudience audience,
      final String resourceType,
      final String resourceId,
      final PreviewContentVersion contentVersion) {
    final Long userId = PreviewCallers.userIdOf(ctx);

    final PreviewTarget target = previewScopes.resolve(resourceType, resourceId);
    if (!target.exists()
        || !authorizationService.decide(ctx, target.requirement(), target.scope()).allowed()) {
      throw new NotFoundException(IdentityMessages.PREVIEW_NOT_FOUND);
    }
    if (audience != PreviewAudience.LEARNER) {
      throw IdentityErrors.previewAudienceNotAllowed();
    }

    // Serialises this user's concurrent starts so the reuse check, the limit and the insert agree.
    userRepository.lockUserById(userId);

    final Instant now = ctx.requestTime();
    final Optional<PreviewSession> reusable =
        previewSessionRepository.findActive(
            userId, audience, resourceType, resourceId, contentVersion, now);
    if (reusable.isPresent()) {
      return PreviewMapper.toPreviewView(reusable.get());
    }
    if (previewSessionRepository.countActive(userId, now) >= previewProperties.maxActivePerUser()) {
      throw IdentityErrors.previewLimitReached();
    }

    final PreviewSession started =
        previewSessionRepository.create(
            PreviewSession.start(
                userId,
                loginSessionIdOf(ctx),
                audience,
                resourceType,
                resourceId,
                contentVersion,
                now,
                previewProperties.ttl()));
    return PreviewMapper.toPreviewView(started);
  }

  /** Null for an identity-provider caller: it has no session row to bind to. */
  private static Long loginSessionIdOf(final RequestContext ctx) {
    return ctx.actor() instanceof Actor.UserActor user
        ? user.findLoginSessionId().orElse(null)
        : null;
  }
}
