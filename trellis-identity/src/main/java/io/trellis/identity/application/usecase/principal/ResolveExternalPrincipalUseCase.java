package io.trellis.identity.application.usecase.principal;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.support.ExternalAccounts;
import io.trellis.identity.application.support.ExternalPrincipalRejectedException;
import io.trellis.identity.domain.user.ExternalIdentityKind;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.ExternalPrincipal;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Finds the active {@code users} row of an externally authenticated principal, creating it on first
 * sight.
 *
 * <p>Deliberately not {@code @Transactional}: a known principal costs one indexed read and no
 * write, and the read after a lost race must happen outside the transaction that failed, never
 * inside it.
 */
@Service
@RequiredArgsConstructor
public class ResolveExternalPrincipalUseCase {
  private final ExternalIdentityRepository identities;
  private final ProvisionExternalPrincipalUseCase provisionExternalPrincipal;

  public Long execute(final RequestContext ctx, final ExternalPrincipal principal) {
    final NewExternalAccount account = ExternalAccounts.toNewAccount(principal, ctx.requestTime());

    final Optional<User> known = findUser(account);
    if (known.isPresent()) {
      return requireActive(known.orElseThrow());
    }

    try {
      return provisionExternalPrincipal.execute(ctx, account);
    } catch (final DuplicateKeyException lostRace) {
      // The other request committed first and our insert rolled back as a whole; read its row.
      return requireActive(
          findUser(account)
              .orElseThrow(
                  () ->
                      new ExternalPrincipalRejectedException(
                          IdentityMessages.EXTERNAL_PRINCIPAL_REJECTED)));
    }
  }

  private Optional<User> findUser(final NewExternalAccount account) {
    final ExternalIdentityKind kind = account.kind();
    return identities.findUser(account.issuer(), kind, account.externalId());
  }

  private static Long requireActive(final User user) {
    if (user.status() != UserStatus.ACTIVE) {
      throw new ExternalPrincipalRejectedException(IdentityMessages.EXTERNAL_PRINCIPAL_INACTIVE);
    }
    return user.id();
  }
}
