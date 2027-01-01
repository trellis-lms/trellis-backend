package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/** Implements {@link ExternalIdentityRepository} over the user and identity repositories. */
@Repository
@RequiredArgsConstructor
public class JpaExternalIdentityRepository implements ExternalIdentityRepository {
  private static final String IDENTITY_UNIQUE_CONSTRAINT = "uq_user_identity_external";
  private static final String EMAIL_UNIQUE_CONSTRAINT = "uq_users_email";

  private final UserJpaRepository users;
  private final UserIdentityJpaRepository identities;

  @Override
  public Optional<User> findUser(
      final String issuer, final UserType kind, final String externalId) {
    return users
        .findByExternalIdentity(issuer, kind.name(), externalId)
        .map(UserEntities::toDomain);
  }

  @Override
  public List<String> emails(final Long userId) {
    return identities.findEmailsByUserId(userId);
  }

  @Override
  public Optional<UserType> externalIdentityKind(final Long userId) {
    return identities.findKindByUserId(userId).map(UserType::valueOf);
  }

  @Override
  public Long createAccount(final NewExternalAccount account) {
    return translatingDuplicates(
        () -> {
          final UserEntity user = users.saveAndFlush(toUserEntity(account));
          identities.saveAndFlush(toIdentityEntity(user.getId(), account));
          return user.getId();
        });
  }

  @Override
  public Optional<Long> findUserId(
      final String issuer, final UserType kind, final String externalId) {
    return users.findIdByExternalIdentity(issuer, kind.name(), externalId);
  }

  @Override
  public User createSignInAccount(final NewUser user, final NewExternalAccount identity) {
    return translatingDuplicates(
        () -> {
          final UserEntity saved = users.saveAndFlush(UserEntities.toEntity(user));
          identities.saveAndFlush(toIdentityEntity(saved.getId(), identity));
          return UserEntities.toDomain(saved);
        });
  }

  @Override
  public void linkIdentity(final Long userId, final NewExternalAccount identity) {
    translatingDuplicates(() -> identities.saveAndFlush(toIdentityEntity(userId, identity)));
  }

  @Override
  public boolean hasIdentitySince(final Long userId, final String issuer, final Instant since) {
    return identities.existsSince(userId, issuer, since);
  }

  private static <T> T translatingDuplicates(final Supplier<T> insert) {
    try {
      return insert.get();
    } catch (final RuntimeException failure) {
      if (isDuplicateAccount(failure)) {
        throw new DuplicateKeyException(IdentityMessages.EXTERNAL_IDENTITY_ALREADY_LINKED, failure);
      }
      throw failure;
    }
  }

  private static UserEntity toUserEntity(final NewExternalAccount account) {
    final UserEntity entity = new UserEntity();
    entity.setType(account.type());
    entity.setDisplayName(account.displayName());
    entity.setStatus(UserStatus.ACTIVE);
    entity.setCreatedAt(account.createdAt());
    entity.setUpdatedAt(account.createdAt());
    return entity;
  }

  private static UserIdentityEntity toIdentityEntity(
      final Long userId, final NewExternalAccount account) {
    final UserIdentityEntity entity = new UserIdentityEntity();
    entity.setUserId(userId);
    entity.setKind(account.type());
    entity.setIssuer(account.issuer());
    entity.setExternalId(account.externalId());
    entity.setEmail(account.email());
    entity.setCreatedAt(account.createdAt());
    return entity;
  }

  private static boolean isDuplicateAccount(final Throwable failure) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException constraint
          && (IDENTITY_UNIQUE_CONSTRAINT.equals(constraint.getConstraintName())
              || EMAIL_UNIQUE_CONSTRAINT.equals(constraint.getConstraintName()))) {
        return true;
      }
    }
    return false;
  }
}
