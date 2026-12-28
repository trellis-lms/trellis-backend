package io.trellis.identity.application.usecase.oauth;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository.LinkRequest;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.SessionOpener;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.identity.domain.user.UserType;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of account linking, for {@link LinkOAuthIdentityUseCase} only: it trusts
 * that the password was verified against the given credentials.
 */
@Service
@RequiredArgsConstructor
public class OpenLinkedSessionUseCase {
  private final UserRepository userRepository;
  private final ExternalIdentityRepository identities;
  private final OAuthLinkRequestRepository linkRequests;
  private final SessionOpener sessionOpener;
  private final AccountAudit accountAudit;

  @Transactional
  public IssuedSession execute(
      final RequestContext ctx,
      final LinkRequest request,
      final UserCredentials verified,
      final Optional<String> upgradedHash,
      final SessionClientMetadata clientMetadata) {
    // The user row is locked before the request row, the same order as issuing a request.
    final User user = userRepository.lockUserById(request.userId());
    SignInGuard.require(user);
    if (!linkRequests.consume(request.id(), ctx.requestTime())) {
      throw IdentityErrors.oauthLinkTokenInvalid();
    }
    requireUnchanged(request, verified, user);

    upgradedHash.ifPresent(
        hash -> userRepository.upgradePasswordHash(user.id(), verified.passwordHash(), hash));
    identities.linkIdentity(
        user.id(),
        new NewExternalAccount(
            UserType.USER,
            user.displayName(),
            request.issuer(),
            request.subject(),
            request.email(),
            ctx.requestTime()));
    accountAudit.identityLinked(ctx, user);

    final IssuedSession session = sessionOpener.open(ctx, user, clientMetadata);
    accountAudit.signedIn(ctx, session);
    return session;
  }

  /** The password check ran outside this transaction, and the request is minutes old. */
  private void requireUnchanged(
      final LinkRequest request, final UserCredentials verified, final User user) {
    final boolean identityChanged =
        !request.email().equals(user.email())
            || identities.findUserId(request.issuer(), UserType.USER, request.subject()).isPresent()
            || identities.hasIdentitySince(user.id(), request.issuer(), request.createdAt());
    if (identityChanged) {
      throw IdentityErrors.oauthLinkTokenInvalid();
    }
    final boolean samePassword =
        userRepository
            .credentialsByEmail(new EmailAddress(request.email()))
            .map(UserCredentials::passwordChangedAt)
            .filter(verified.passwordChangedAt()::equals)
            .isPresent();
    if (!samePassword) {
      throw IdentityErrors.invalidCredentials();
    }
  }
}
