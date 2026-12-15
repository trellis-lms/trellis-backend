package io.trellis.identity.application.port;

import io.trellis.identity.domain.action.UserActionToken;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import java.time.Instant;
import java.util.Optional;

/** Persistence boundary for native users and one-time user actions. */
public interface UserRepository {
  User createUser(NewUser user, String passwordHash);

  Optional<UserCredentials> credentialsByEmail(EmailAddress email);

  Optional<User> userByEmail(EmailAddress email);

  Optional<User> userById(Long id);

  /**
   * Locks the {@code users} row ({@code FOR NO KEY UPDATE}) and returns its current state. Sign-in
   * takes this lock before touching {@code user_session}, never the other way round.
   *
   * <p>The weaker lock mode matters since rows of other tables reference {@code users}: inserting a
   * session, token or grant takes {@code FOR KEY SHARE} on the user, which a plain {@code FOR
   * UPDATE} would block. This mode still excludes every other lock holder of the same mode, so
   * sign-in, refresh, reset and token issuance of one account stay serialized.
   */
  User lockUserById(Long id);

  void createActionToken(
      Long userId, UserActionType type, String tokenHash, Instant expiresAt, Instant createdAt);

  Optional<UserActionToken> lockActiveActionToken(
      String tokenHash, UserActionType type, Instant now);

  void consumeActionToken(Long id, Instant consumedAt);

  void verifyEmail(Long userId, Instant verifiedAt);

  void changePassword(Long userId, String passwordHash, Instant changedAt);
}
