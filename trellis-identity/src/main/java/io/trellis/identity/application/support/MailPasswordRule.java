package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.MailServerPolicy;
import io.trellis.identity.application.usecase.mailsettings.MailSettingsForm;
import io.trellis.identity.domain.mail.MailSettings;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** When a stored password may stand in for one that was not typed. */
@Component
@RequiredArgsConstructor
public class MailPasswordRule {
  private final MailServerPolicy policy;

  /** True when the stored password applies; false when the form carries its own or needs none. */
  public boolean keepsStored(final MailSettingsForm form, final Optional<MailSettings> stored) {
    if (form.username() == null) {
      if (!policy.allowsAnonymous()) {
        throw IdentityErrors.mailUsernameRequired();
      }
      return false;
    }
    if (form.password() != null) {
      return false;
    }
    final boolean usable =
        stored
            .filter(current -> current.password() != null)
            .filter(
                current ->
                    current.sameConnection(
                        form.host(), form.port(), form.security(), form.username()))
            .isPresent();
    if (!usable) {
      throw IdentityErrors.mailPasswordRequired();
    }
    return true;
  }
}
