package io.trellis.identity.application.port;

import io.trellis.identity.domain.action.UserActionToken;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Instant;
import java.util.Optional;

/** Persistence boundary for native users and one-time user actions. */
public interface UserRepository {
  User createUser(NewUser user, String passwordHash);

  Optional<UserCredentials> credentialsByEmail(EmailAddress email);

  Optional<User> userByEmail(EmailAddress email);

  Optional<User> userById(Long id);

  /** Loads no user row, so the caller can lock it afresh. */
  Optional<Long> userIdByEmail(EmailAddress email);

  /** Removes the password, if any; the account can get a new one through password reset. */
  void deleteCredential(Long userId);

  /** Makes every outstanding email link and code of the account useless. */
  void consumeActionTokens(Long userId, Instant consumedAt);

  /** Makes the outstanding links or codes of one kind useless. */
  void consumeActionTokens(Long userId, UserActionType type, Instant consumedAt);

  void changeDisplayName(Long userId, String displayName, Instant changedAt);

  /** Moves the account to a verified address; one still pending verification becomes active. */
  void changeEmail(Long userId, String email, Instant changedAt);

  /** Keeps the row, without what identifies the person, disabled. */
  void anonymise(Long userId, String deletedName, Instant changedAt);

  /** Removes the row. Only for an account nothing else points at. */
  void delete(Long userId);

  /**
   * Locks the {@code users} row ({@code FOR UPDATE}) and returns its current state. Sign-in takes
   * this lock before touching {@code user_session}, never the other way round.
   */
  User lockUserById(Long id);

  /**
   * Like {@link #lockUserById}, but empty when no such user exists. It must be the first read of
   * this user in the transaction: a row already loaded would keep its stale state.
   */
  Optional<User> findAndLockUserById(Long id);

  /** Sets the lifecycle status. The caller holds the row lock and has checked the transition. */
  void changeStatus(Long userId, UserStatus status, Instant changedAt);

  void createActionToken(
      Long userId, UserActionType type, String tokenHash, Instant expiresAt, Instant createdAt);

  /** A verification link that moves the account to {@code newEmail} when opened. */
  void createEmailChangeToken(
      Long userId, String newEmail, String tokenHash, Instant expiresAt, Instant createdAt);

  Optional<UserActionToken> lockActiveActionToken(
      String tokenHash, UserActionType type, Instant now);

  void consumeActionToken(Long id, Instant consumedAt);

  /** Activates an account still pending verification; false, changing nothing, for any other. */
  boolean verifyEmail(Long userId, Instant verifiedAt);

  /** Sets the password, creating the credential of an account that has none. */
  void changePassword(Long userId, String passwordHash, Instant changedAt);

  /** Like {@link #changePassword}, for a password the account's owner must replace at sign-in. */
  void setTemporaryPassword(Long userId, String passwordHash, Instant changedAt);

  /**
   * Stores a new hash of the same password, only while {@code currentHash} is still the stored one,
   * so a concurrent password change wins. The password change time is left alone.
   */
  void upgradePasswordHash(Long userId, String currentHash, String upgradedHash);
}
