package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserType;
import java.util.Optional;

/** Persistence boundary for principals that sign in through an external identity provider. */
public interface ExternalIdentityRepository {
  /** One indexed read; the whole cost of a repeat sign-in. */
  Optional<User> findUser(String issuer, UserType kind, String externalId);

  /**
   * The kind of external identity behind a user row, or empty for a native account. An external
   * principal must never be treated as a native account (and so never get its default roles).
   */
  Optional<UserType> externalIdentityKind(Long userId);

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
