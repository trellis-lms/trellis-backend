package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.action.UserActionToken;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.infrastructure.persistence.action.UserActionTokenEntity;
import io.trellis.identity.infrastructure.persistence.action.UserActionTokenJpaRepository;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * Implements the module's persistence port over Spring Data JPA.
 *
 * <p>Its job is translation only: the application layer asks in domain terms, and each method here
 * is one repository call plus a mapping. Anything that needed a hand-written statement - the row
 * locks, the guarded updates - is a {@code @Query} on the Spring Data interfaces next to this
 * class.
 *
 * <p>New entities use repository save with generated Long IDs. Explicit flushes preserve
 * duplicate-email error translation and the user-level serialization lock. Sessions have their own
 * adapter, {@code JpaUserSessionRepository}.
 */
@Repository
@RequiredArgsConstructor
public class JpaUserRepository implements UserRepository {
  private static final String EMAIL_UNIQUE_CONSTRAINT = "uq_users_email";

  private final UserJpaRepository users;
  private final UserCredentialJpaRepository credentials;
  private final UserActionTokenJpaRepository actionTokens;

  @Override
  public User createUser(final NewUser user, final String passwordHash) {
    try {
      final UserEntity saved = users.saveAndFlush(UserEntities.toEntity(user));
      credentials.saveAndFlush(
          UserEntities.toCredentialEntity(saved.getId(), passwordHash, user.createdAt()));
      return UserEntities.toDomain(saved);
    } catch (final RuntimeException failure) {
      if (isDuplicateEmail(failure)) {
        throw new DuplicateKeyException(IdentityMessages.EMAIL_ALREADY_REGISTERED);
      }
      throw failure;
    }
  }

  @Override
  public Optional<UserCredentials> credentialsByEmail(final EmailAddress email) {
    return users.findByEmail(email.value()).flatMap(this::toCredentials);
  }

  @Override
  public Optional<User> userByEmail(final EmailAddress email) {
    return users.findByEmail(email.value()).map(UserEntities::toDomain);
  }

  @Override
  public Optional<User> userById(final Long id) {
    return users.findById(id).map(UserEntities::toDomain);
  }

  @Override
  public Optional<Long> userIdByEmail(final EmailAddress email) {
    return users.findIdByEmail(email.value());
  }

  @Override
  public void deleteCredential(final Long userId) {
    credentials.deleteByUser(userId);
  }

  @Override
  public void consumeActionTokens(final Long userId, final Instant consumedAt) {
    for (final UserActionType type : UserActionType.values()) {
      consumeActionTokens(userId, type, consumedAt);
    }
  }

  @Override
  public void consumeActionTokens(
      final Long userId, final UserActionType type, final Instant consumedAt) {
    actionTokens.consumeOutstanding(userId, type.name(), consumedAt);
  }

  @Override
  public void changeDisplayName(
      final Long userId, final String displayName, final Instant changedAt) {
    users.changeDisplayName(userId, displayName, changedAt);
  }

  @Override
  public User lockUserById(final Long id) {
    return UserEntities.toDomain(lockUser(id));
  }

  @Override
  public Optional<User> findAndLockUserById(final Long id) {
    users.flush();
    return users.lockById(id).map(UserEntities::toDomain);
  }

  @Override
  public void changeStatus(final Long userId, final UserStatus status, final Instant changedAt) {
    users.changeStatus(userId, status.name(), changedAt);
  }

  @Override
  public void createActionToken(
      final Long userId,
      final UserActionType type,
      final String tokenHash,
      final Instant expiresAt,
      final Instant createdAt) {
    saveToken(UserEntities.toActionTokenEntity(userId, type, tokenHash, expiresAt, createdAt));
  }

  @Override
  public void createEmailChangeToken(
      final Long userId,
      final String newEmail,
      final String tokenHash,
      final Instant expiresAt,
      final Instant createdAt) {
    final UserActionTokenEntity token =
        UserEntities.toActionTokenEntity(
            userId, UserActionType.VERIFY_EMAIL, tokenHash, expiresAt, createdAt);
    token.setNewEmail(newEmail);
    saveToken(token);
  }

  private void saveToken(final UserActionTokenEntity token) {
    lockUser(token.getUserId());
    actionTokens.consumeOutstanding(
        token.getUserId(), token.getTokenType().name(), token.getCreatedAt());
    actionTokens.save(token);
  }

  @Override
  public void changeEmail(final Long userId, final String email, final Instant changedAt) {
    users.changeEmail(
        userId, email, changedAt, UserStatus.ACTIVE.name(), UserStatus.PENDING_VERIFICATION.name());
  }

  @Override
  public void anonymise(final Long userId, final String deletedName, final Instant changedAt) {
    users.anonymise(userId, deletedName, UserStatus.DISABLED.name(), changedAt);
  }

  @Override
  public void delete(final Long userId) {
    users.deleteRow(userId);
  }

  @Override
  public Optional<UserActionToken> lockActiveActionToken(
      final String tokenHash, final UserActionType type, final Instant now) {
    final Optional<Long> userId = actionTokens.userIdByHash(tokenHash, type.name());
    if (userId.isEmpty()) {
      return Optional.empty();
    }
    // The user row is locked before the token row, the same order as issuance.
    lockUser(userId.orElseThrow());

    return actionTokens.lockActive(tokenHash, type.name(), now).flatMap(this::toActionToken);
  }

  @Override
  public void consumeActionToken(final Long id, final Instant consumedAt) {
    actionTokens.consume(id, consumedAt);
  }

  @Override
  public boolean verifyEmail(final Long userId, final Instant verifiedAt) {
    return users.markEmailVerified(
            userId, verifiedAt, UserStatus.ACTIVE.name(), UserStatus.PENDING_VERIFICATION.name())
        == 1;
  }

  @Override
  public void changePassword(
      final Long userId, final String passwordHash, final Instant changedAt) {
    credentials.changePassword(userId, passwordHash, changedAt, false);
  }

  @Override
  public void setTemporaryPassword(
      final Long userId, final String passwordHash, final Instant changedAt) {
    credentials.changePassword(userId, passwordHash, changedAt, true);
  }

  @Override
  public void upgradePasswordHash(
      final Long userId, final String currentHash, final String upgradedHash) {
    credentials.replaceHash(userId, currentHash, upgradedHash);
  }

  private Optional<UserCredentials> toCredentials(final UserEntity user) {
    return credentials
        .findByUserId(user.getId())
        .map(
            credential ->
                new UserCredentials(
                    UserEntities.toDomain(user),
                    credential.getPasswordHash(),
                    credential.getPasswordChangedAt(),
                    credential.isMustChange()));
  }

  private Optional<UserActionToken> toActionToken(final UserActionTokenEntity token) {
    return userById(token.getUserId())
        .map(
            user ->
                new UserActionToken(
                    token.getId(), user, token.getTokenType(), token.getNewEmail()));
  }

  private UserEntity lockUser(final Long id) {
    // Flush a newly registered user before taking the shared user-level serialization lock.
    users.flush();
    return users
        .lockById(id)
        .orElseThrow(() -> new IllegalStateException(IdentityMessages.USER_NOT_FOUND));
  }

  private static boolean isDuplicateEmail(final Throwable failure) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException constraint
          && EMAIL_UNIQUE_CONSTRAINT.equals(constraint.getConstraintName())) {
        return true;
      }
    }
    return false;
  }
}
