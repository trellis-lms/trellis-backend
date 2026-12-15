package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.user.User;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/**
 * One active session per account; the latest sign-in wins (ADR 0009). Sign-in locks the {@code
 * users} row so two concurrent sign-ins serialise and the later commit ends the earlier session.
 */
@RequiredArgsConstructor
public final class SingleSessionPolicy implements SessionConcurrencyPolicy {
  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final PreviewSessionRepository previewSessionRepository;
  private final Duration refreshGrace;

  @Override
  public void beforeSignIn(final User user) {
    // The account may have been disabled between the password check and the lock.
    SignInGuard.require(userRepository.lockUserById(user.id()));
  }

  @Override
  public List<Long> afterSignIn(
      final Long userId, final Long newSessionId, final Instant signedInAt) {
    final List<Long> replaced =
        userSessionRepository.replaceOtherActiveSessions(userId, newSessionId, signedInAt);
    // A preview belongs to the session that started it; the replaced session can no longer use it.
    previewSessionRepository.endActiveForUser(userId, signedInAt);
    return replaced;
  }

  @Override
  public Optional<TrellisException> endedSessionRejection(final SessionEndReason reason) {
    return reason == SessionEndReason.REPLACED
        ? Optional.of(IdentityErrors.sessionReplaced())
        : Optional.empty();
  }

  @Override
  public RotatedRefreshTokenUse rotatedRefreshTokenUse(
      final UserSession session, final Instant presentedAt) {
    final Instant graceEnd = session.rotatedAt().plus(refreshGrace);
    return presentedAt.isAfter(graceEnd)
        ? RotatedRefreshTokenUse.REPLAY
        : RotatedRefreshTokenUse.SUPERSEDED;
  }
}
