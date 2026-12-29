package io.trellis.identity.application.usecase.authentication;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.SessionOpener;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of {@link ReplaceTemporaryPasswordUseCase} only: it trusts that the
 * temporary password was verified against the given credentials.
 */
@Service
@RequiredArgsConstructor
public class OpenReplacedPasswordSessionUseCase {

  private final UserRepository userRepository;
  private final SessionOpener sessionOpener;
  private final AccountAudit accountAudit;

  @Audited(
      action = IdentityAuditActions.LOGIN,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result.sessionId()",
      actor = "#result.actor()")
  @Transactional
  public IssuedSession execute(
      final RequestContext ctx,
      final UserCredentials verified,
      final String newPasswordHash,
      final SessionClientMetadata clientMetadata) {
    // Under the row lock that the administrator, password reset and suspension also take, make sure
    // the temporary password is still the stored one.
    final User user = userRepository.lockUserById(verified.user().id());
    SignInGuard.require(user);
    final boolean unchanged =
        userRepository
            .credentialsByEmail(EmailAddress.of(user.email()))
            .map(UserCredentials::passwordChangedAt)
            .filter(verified.passwordChangedAt()::equals)
            .isPresent();
    if (!unchanged) {
      throw IdentityErrors.invalidCredentials();
    }

    final Instant now = ctx.requestTime();
    userRepository.changePassword(user.id(), newPasswordHash, now);
    // Only reset codes: the notice that an administrator set the password must still be mailed.
    userRepository.consumeActionTokens(user.id(), UserActionType.RESET_PASSWORD, now);

    final IssuedSession session = sessionOpener.open(ctx, user, clientMetadata);
    accountAudit.passwordReplaced(ctx.withActor(session.actor()), user.id());
    return session;
  }
}
