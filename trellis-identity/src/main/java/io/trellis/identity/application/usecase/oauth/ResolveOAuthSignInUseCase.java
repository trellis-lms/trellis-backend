package io.trellis.identity.application.usecase.oauth;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository;
import io.trellis.identity.application.port.OAuthLinkRequestRepository.NewLinkRequest;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.ExternalAccounts;
import io.trellis.identity.application.support.ExternalPrincipalRejectedException;
import io.trellis.identity.application.support.OAuthLinkPolicy;
import io.trellis.identity.application.support.SessionOpener;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.application.view.OAuthSignInOutcome;
import io.trellis.identity.application.view.ProviderIdentity;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.ExternalIdentityLimits;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of external sign-in, for {@link OAuthSignInUseCase} only: it trusts that
 * the identity was verified and its email is verified. The identity is {@code (issuer, subject)};
 * the email only finds an account that must then prove itself with its password.
 */
@Service
@RequiredArgsConstructor
public class ResolveOAuthSignInUseCase {
  private final UserRepository userRepository;
  private final ExternalIdentityRepository identities;
  private final OAuthLinkRequestRepository linkRequests;
  private final UserSessionRepository userSessionRepository;
  private final TokenCodec tokenCodec;
  private final SessionOpener sessionOpener;
  private final AccountAudit accountAudit;

  @Transactional
  public OAuthSignInOutcome execute(
      final RequestContext ctx,
      final ProviderIdentity identity,
      final SessionClientMetadata clientMetadata) {
    final NewExternalAccount account = toAccount(ctx, identity);

    final Optional<Long> linkedUserId = linkedUserId(account);
    if (linkedUserId.isPresent()) {
      final User linked = userRepository.lockUserById(linkedUserId.orElseThrow());
      return signIn(ctx, linked, clientMetadata);
    }

    final EmailAddress email = EmailAddress.of(account.email());
    final Optional<Long> ownerId = userRepository.userIdByEmail(email);
    if (ownerId.isEmpty()) {
      return signIn(ctx, provision(ctx, email, account), clientMetadata);
    }

    final User owner = userRepository.lockUserById(ownerId.orElseThrow());
    // A concurrent sign-in of the same person may have linked it while this one waited.
    if (linkedUserId(account).equals(ownerId)) {
      return signIn(ctx, owner, clientMetadata);
    }
    if (owner.type() != UserType.USER) {
      throw IdentityErrors.oauthAccountConflict();
    }

    return switch (owner.status()) {
      case DISABLED -> throw IdentityErrors.userDisabled();
      case PENDING_VERIFICATION -> signIn(ctx, takeOver(ctx, owner, account), clientMetadata);
      case ACTIVE -> requireLink(ctx, email, account);
    };
  }

  private Optional<Long> linkedUserId(final NewExternalAccount account) {
    return identities.findUserId(account.issuer(), UserType.USER, account.externalId());
  }

  private OAuthSignInOutcome signIn(
      final RequestContext ctx, final User user, final SessionClientMetadata clientMetadata) {
    SignInGuard.require(user);
    // An account without a login email is an external principal and never gets a native session.
    if (user.email() == null) {
      throw IdentityErrors.oauthAccountConflict();
    }

    final IssuedSession session = sessionOpener.open(ctx, user, clientMetadata);
    accountAudit.signedIn(ctx, session);
    return new OAuthSignInOutcome.SignedIn(session);
  }

  private User provision(
      final RequestContext ctx, final EmailAddress email, final NewExternalAccount account) {
    final Instant now = ctx.requestTime();
    final User created =
        identities.createSignInAccount(
            new NewUser(
                UserType.USER,
                email.value(),
                account.displayName(),
                UserStatus.ACTIVE,
                now,
                now,
                now),
            account);

    accountAudit.provisioned(ctx, created);
    return created;
  }

  /**
   * The provider has proven the address of a registration that never did. Whoever registered it may
   * not be its owner, so the password, emailed links and sessions they could hold are all removed.
   */
  private User takeOver(
      final RequestContext ctx, final User pending, final NewExternalAccount account) {
    final Long userId = pending.id();
    final Instant now = ctx.requestTime();

    userRepository.verifyEmail(userId, now);
    userRepository.deleteCredential(userId);
    userRepository.consumeActionTokens(userId, now);
    userSessionRepository.endSessionsOfUser(userId, SessionEndReason.PASSWORD_RESET, now);
    userRepository.changeDisplayName(userId, account.displayName(), now);
    identities.linkIdentity(userId, account);
    accountAudit.identityLinked(ctx, pending);

    return userRepository.lockUserById(userId);
  }

  private OAuthSignInOutcome requireLink(
      final RequestContext ctx, final EmailAddress email, final NewExternalAccount account) {
    // Without a password there is nothing to prove ownership with, so never relink by email alone.
    final User owner =
        userRepository
            .credentialsByEmail(email)
            .orElseThrow(IdentityErrors::oauthAccountConflict)
            .user();

    final Instant now = ctx.requestTime();
    final Instant expiresAt = now.plus(OAuthLinkPolicy.TTL);
    final SecretToken linkToken = tokenCodec.issue(TokenType.ACTION);
    linkRequests.create(
        new NewLinkRequest(
            owner.id(),
            account.issuer(),
            account.externalId(),
            email.value(),
            linkToken.hash(),
            expiresAt,
            now));

    return new OAuthSignInOutcome.LinkRequired(linkToken.raw(), email.value(), expiresAt);
  }

  private static NewExternalAccount toAccount(
      final RequestContext ctx, final ProviderIdentity identity) {
    final String email = identity.email();
    if (email == null || email.isBlank() || email.length() > ExternalIdentityLimits.EMAIL) {
      throw IdentityErrors.oauthSignInRejected();
    }
    try {
      return ExternalAccounts.toNewAccount(
          new ExternalPrincipal(
              ExternalPrincipalKind.USER,
              identity.issuer(),
              identity.subject(),
              identity.name(),
              EmailAddress.of(email).value()),
          ctx.requestTime());
    } catch (final ExternalPrincipalRejectedException unusableClaim) {
      throw IdentityErrors.oauthSignInRejected();
    }
  }
}
