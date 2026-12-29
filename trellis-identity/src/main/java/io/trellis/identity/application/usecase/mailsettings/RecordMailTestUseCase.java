package io.trellis.identity.application.usecase.mailsettings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.domain.mail.MailSettings;
import io.trellis.identity.domain.mail.MailTestOutcome;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Audits a test, and keeps its result when what was tested is what is stored. */
@Service
@RequiredArgsConstructor
public class RecordMailTestUseCase {
  private final MailSettingsRepository settings;
  private final MailServers servers;

  @Transactional
  @Audited(
      action = IdentityAuditActions.MAIL_SETTINGS_TESTED,
      aggregateType = IdentityAuditActions.MAIL_SETTINGS_AGGREGATE_TYPE)
  @Observed(name = "identity.mail-settings.record-test")
  public void execute(
      final RequestContext ctx, final MailSettingsForm form, final MailTestOutcome outcome) {
    settings
        .find()
        .filter(stored -> isStored(stored, form))
        .ifPresent(stored -> settings.recordTest(stored.version(), ctx.requestTime(), outcome));
  }

  private boolean isStored(final MailSettings stored, final MailSettingsForm form) {
    return stored.sameConnection(form.host(), form.port(), form.security(), form.username())
        && Objects.equals(stored.fromAddress(), form.fromAddress())
        && Objects.equals(stored.fromName(), form.fromName())
        && (form.password() == null || form.password().equals(servers.passwordOf(stored)));
  }
}
