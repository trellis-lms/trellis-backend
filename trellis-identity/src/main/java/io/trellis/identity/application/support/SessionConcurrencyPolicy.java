package io.trellis.identity.application.support;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.user.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * How many native sessions an account may hold (ADR 0009). Selected once by {@code IdentityModule}
 * from {@code trellis.identity.single-session.enabled}, so use cases and bearer authentication
 * never test the flag themselves.
 */
public interface SessionConcurrencyPolicy {

  /** Runs before the new session is written; may serialise concurrent sign-ins of the account. */
  void beforeSignIn(User user);

  /** Ends the sessions the new one supersedes and returns their IDs. */
  List<Long> afterSignIn(Long userId, Long newSessionId, Instant signedInAt);

  /**
   * The specific rejection for a request or refresh carrying a token of a session that ended for
   * {@code reason}; empty means the ordinary invalid-token rejection.
   */
  Optional<TrellisException> endedSessionRejection(SessionEndReason reason);

  /** Classifies a refresh presenting the token {@code session} rotated away from. */
  RotatedRefreshTokenUse rotatedRefreshTokenUse(UserSession session, Instant presentedAt);
}
