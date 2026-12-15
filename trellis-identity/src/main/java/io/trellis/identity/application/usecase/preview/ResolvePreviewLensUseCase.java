package io.trellis.identity.application.usecase.preview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.Actor;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.preview.PreviewLens;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.PreviewProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.PreviewScopes;
import io.trellis.identity.application.support.PreviewScopes.PreviewTarget;
import io.trellis.identity.domain.preview.PreviewSession;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns the preview id of a request into the lens it runs under, on every request that names one.
 *
 * <p>It fails closed with one answer ({@code PREVIEW_NOT_ACTIVE}, 410) for every way a preview can
 * be unusable: malformed or unknown id, another user's preview, ended or expired, started by
 * another login session, an account that is no longer active, or a caller who no longer holds the
 * resource's preview permission. The client reacts to one thing, leaving the preview, and learns
 * nothing about why, so ids cannot be probed.
 */
@Service
@RequiredArgsConstructor
public class ResolvePreviewLensUseCase {
  /**
   * A busy page makes many requests a second; sliding the expiry on each would write on each. The
   * expiry moves only once at least this much of the window has been used.
   */
  private static final Duration SLIDE_THRESHOLD = Duration.ofMinutes(1);

  private final PreviewSessionRepository previewSessionRepository;
  private final UserRepository userRepository;
  private final PreviewScopes previewScopes;
  private final AuthorizationService authorizationService;
  private final PreviewProperties previewProperties;

  @Transactional
  @Observed(name = "identity.preview.resolve")
  public PreviewLens execute(final RequestContext ctx, final String rawPreviewId) {
    final Long userId =
        ActorIds.userIdOf(ctx.actor()).orElseThrow(IdentityErrors::previewNotActive);
    final long previewId = parse(rawPreviewId);

    final PreviewSession session =
        previewSessionRepository
            .findById(previewId)
            .filter(found -> found.isOwnedBy(userId))
            .orElseThrow(IdentityErrors::previewNotActive);

    final Instant now = ctx.requestTime();
    if (!session.isActive(now)
        || !isBoundTo(session, ctx.actor())
        || !isActiveAccount(userId)
        || !stillMayPreview(ctx, session)) {
      throw IdentityErrors.previewNotActive();
    }

    slideIfDue(session, now);
    return new PreviewLens(
        session.id(),
        session.audience(),
        ResourceScope.of(session.resourceType(), session.resourceId()),
        session.contentVersion());
  }

  private static long parse(final String raw) {
    try {
      return EntityIds.parse(raw);
    } catch (IllegalArgumentException malformed) {
      throw IdentityErrors.previewNotActive();
    }
  }

  /**
   * A preview started in one login is unusable from another; an identity-provider caller has none.
   */
  private static boolean isBoundTo(final PreviewSession session, final Actor actor) {
    if (session.userSessionId() == null) {
      return true;
    }
    return actor instanceof Actor.UserActor user
        && user.findLoginSessionId().filter(session.userSessionId()::equals).isPresent();
  }

  private boolean isActiveAccount(final Long userId) {
    return userRepository
        .userById(userId)
        .filter(user -> user.status() == UserStatus.ACTIVE)
        .isPresent();
  }

  /** The caller's own permissions, checked as they are now and without the lens being resolved. */
  private boolean stillMayPreview(final RequestContext ctx, final PreviewSession session) {
    final Optional<PreviewTarget> target = targetOf(session);
    return target.isPresent()
        && target.get().exists()
        && authorizationService
            .decide(ctx, target.get().requirement(), target.get().scope())
            .allowed();
  }

  private Optional<PreviewTarget> targetOf(final PreviewSession session) {
    try {
      return Optional.of(previewScopes.resolve(session.resourceType(), session.resourceId()));
    } catch (TrellisException unregistered) {
      return Optional.empty();
    }
  }

  private void slideIfDue(final PreviewSession session, final Instant now) {
    final Duration ttl = previewProperties.ttl();
    if (session.expiresAt().isAfter(now.plus(ttl).minus(SLIDE_THRESHOLD))) {
      return;
    }
    previewSessionRepository.update(session.slide(now, ttl));
  }
}
