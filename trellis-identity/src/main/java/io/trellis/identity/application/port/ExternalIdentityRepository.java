package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Persistence boundary for principals that sign in through an external identity provider. */
public interface ExternalIdentityRepository {
  /** One indexed read; the whole cost of a repeat sign-in. */
  Optional<User> findUser(String issuer, UserType kind, String externalId);

  /** The addresses the providers of this account reported. */
  List<String> emails(Long userId);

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

  /** Like {@link #findUser} but loads no user row, so the caller can lock it afresh. */
  Optional<Long> findUserId(String issuer, UserType kind, String externalId);

  /**
   * Inserts an account that signs in through the first-party provider: it has a login email and no
   * password. Same transaction and duplicate rules as {@link #createAccount}, for either unique
   * key.
   */
  User createSignInAccount(NewUser user, NewExternalAccount identity);

  /** Adds an identity to an existing account; duplicate rules as {@link #createAccount}. */
  void linkIdentity(Long userId, NewExternalAccount identity);

  /** Whether the account gained an identity of this issuer at or after {@code since}. */
  boolean hasIdentitySince(Long userId, String issuer, Instant since);
}
