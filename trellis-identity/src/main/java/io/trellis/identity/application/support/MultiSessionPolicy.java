package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.user.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Unlimited concurrent sessions: the behaviour while single-session enforcement is off. */
public final class MultiSessionPolicy implements SessionConcurrencyPolicy {

  @Override
  public void beforeSignIn(final User user) {
    // Sign-ins of one account do not interact, so nothing needs serialising.
  }

  @Override
  public List<Long> afterSignIn(
      final Long userId, final Long newSessionId, final Instant signedInAt) {
    return List.of();
  }

  @Override
  public Optional<TrellisException> endedSessionRejection(final SessionEndReason reason) {
    return Optional.empty();
  }

  @Override
  public RotatedRefreshTokenUse rotatedRefreshTokenUse(
      final UserSession session, final Instant presentedAt) {
    return RotatedRefreshTokenUse.INVALID;
  }
}
