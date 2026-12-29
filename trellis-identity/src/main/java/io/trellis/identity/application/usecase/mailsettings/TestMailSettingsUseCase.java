package io.trellis.identity.application.usecase.mailsettings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.MailServerGateway;
import io.trellis.identity.application.port.MailServerPolicy;
import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.MailPasswordRule;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.application.view.MailTestResult;
import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailSettings;
import io.trellis.identity.domain.mail.MailTestOutcome;
import io.trellis.identity.domain.user.User;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Sends a test mail with the values in the form to the signed-in administrator, never to an address
 * of the request. No transaction is open while the mail server is talked to.
 */
@Service
@RequiredArgsConstructor
public class TestMailSettingsUseCase {
  private final MailSettingsRepository settings;
  private final MailServers servers;
  private final MailServerPolicy policy;
  private final MailPasswordRule passwordRule;
  private final MailServerGateway gateway;
  private final UserRepository users;
  private final RecordMailTestUseCase recordMailTest;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.MAIL_SETTINGS_MANAGE)
  @Observed(name = "identity.mail-settings.test")
  public MailTestResult execute(final RequestContext ctx, final MailSettingsForm form) {
    final String recipient =
        ActorIds.userIdOf(ctx.actor())
            .flatMap(users::userById)
            .map(User::email)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    final Optional<MailSettings> stored = settings.find();
    policy.requireAllowed(form.host(), form.port());
    final boolean kept = passwordRule.keepsStored(form, stored);
    final String password = kept ? servers.passwordOf(stored.orElseThrow()) : form.password();

    final MailTestOutcome outcome =
        gateway.sendTest(
            new MailServer(
                form.host(),
                form.port(),
                form.security(),
                form.username(),
                password,
                form.fromName(),
                form.fromAddress()),
            recipient,
            ctx.locale());
    recordMailTest.execute(ctx, form, outcome);
    return new MailTestResult(outcome);
  }
}
