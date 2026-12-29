package io.trellis.identity.application.usecase.mailsettings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.support.MailSettingsViews;
import io.trellis.identity.application.view.MailSettingsView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetMailSettingsUseCase {
  private final MailSettingsViews views;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.MAIL_SETTINGS_MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "identity.mail-settings.get")
  public MailSettingsView execute(final RequestContext ctx) {
    return views.current();
  }
}
