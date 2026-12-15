package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.ExternalIdentityKind;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.User;
import java.util.Optional;

/** Persistence boundary for principals that sign in through an external identity provider. */
public interface ExternalIdentityRepository {
  /** One indexed read; the whole cost of a repeat sign-in. */
  Optional<User> findUser(String issuer, ExternalIdentityKind kind, String externalId);

  /** Whether the user row belongs to an external principal rather than a native account. */
  boolean hasExternalIdentity(Long userId);

  /**
   * Inserts the {@code users} row and its identity and flushes both. Must run in the caller's
   * transaction.
   *
   * @throws org.springframework.dao.DuplicateKeyException when the identity already exists; the
   *     caller's transaction is then unusable and must roll back before anything is read again
   * @return the new user's id
   */
  Long createAccount(NewExternalAccount account);
}
