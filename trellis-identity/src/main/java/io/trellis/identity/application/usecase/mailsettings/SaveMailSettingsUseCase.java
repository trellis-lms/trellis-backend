package io.trellis.identity.application.usecase.mailsettings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.MailServerPolicy;
import io.trellis.identity.application.port.MailSettingCipher;
import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.application.support.MailPasswordRule;
import io.trellis.identity.application.support.MailSettingsViews;
import io.trellis.identity.application.view.MailSettingsView;
import io.trellis.identity.domain.mail.MailSettings;
import io.trellis.identity.domain.mail.SealedPassword;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores the mail server, which every instance uses from its next mail on. Not {@code @Idempotent}:
 * that would store the request and with it the password; the version already refuses a replay.
 */
@Service
@RequiredArgsConstructor
public class SaveMailSettingsUseCase {
  private final MailSettingsRepository settings;
  private final MailSettingCipher cipher;
  private final MailServerPolicy policy;
  private final MailPasswordRule passwordRule;
  private final MailSettingsViews views;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.MAIL_SETTINGS_MANAGE)
  @Transactional
  @Audited(
      action = IdentityAuditActions.MAIL_SETTINGS_UPDATED,
      aggregateType = IdentityAuditActions.MAIL_SETTINGS_AGGREGATE_TYPE)
  @Observed(name = "identity.mail-settings.save")
  public MailSettingsView execute(
      final RequestContext ctx, final MailSettingsForm form, final long expectedVersion) {
    final Optional<MailSettings> stored = settings.find();
    if (stored.map(MailSettings::version).orElse(0L) != expectedVersion) {
      throw IdentityErrors.mailSettingsVersionMismatch();
    }
    policy.requireAllowed(form.host(), form.port());

    final Instant now = ctx.requestTime();
    final boolean kept = passwordRule.keepsStored(form, stored);
    final SealedPassword password = kept ? stored.orElseThrow().password() : sealed(form);
    final Instant passwordChangedAt =
        kept ? stored.orElseThrow().passwordChangedAt() : password == null ? null : now;
    // A test of another server says nothing about this one.
    final Optional<MailSettings> stillTested =
        stored.filter(current -> kept && sameSender(current, form));
    final MailSettings next =
        new MailSettings(
            form.host(),
            form.port(),
            form.security(),
            form.username(),
            password,
            passwordChangedAt,
            form.fromName(),
            form.fromAddress(),
            expectedVersion + 1,
            now,
            ActorIds.userIdOf(ctx.actor()).orElse(null),
            stillTested.map(MailSettings::lastTestAt).orElse(null),
            stillTested.map(MailSettings::lastTestOutcome).orElse(null));
    final boolean written =
        stored.isPresent() ? settings.update(next, expectedVersion) : settings.create(next);
    if (!written) {
      throw IdentityErrors.mailSettingsVersionMismatch();
    }
    return views.current();
  }

  private SealedPassword sealed(final MailSettingsForm form) {
    return form.username() == null || form.password() == null
        ? null
        : cipher.seal(form.host(), form.port(), form.security(), form.username(), form.password());
  }

  private static boolean sameSender(final MailSettings current, final MailSettingsForm form) {
    return Objects.equals(current.fromAddress(), form.fromAddress())
        && Objects.equals(current.fromName(), form.fromName());
  }
}
