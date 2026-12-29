package io.trellis.identity.application.mapper;

import io.trellis.identity.application.view.MailSettingsView;
import io.trellis.identity.domain.mail.MailSettings;

public final class MailSettingsMapper {
  private MailSettingsMapper() {}

  public static MailSettingsView toView(final MailSettings stored, final String updatedByName) {
    return new MailSettingsView(
        true,
        true,
        stored.host(),
        stored.port(),
        stored.security(),
        stored.username(),
        stored.password() != null,
        stored.passwordChangedAt(),
        stored.fromName(),
        stored.fromAddress(),
        stored.version(),
        stored.updatedAt(),
        updatedByName,
        stored.lastTestAt(),
        stored.lastTestOutcome());
  }

  public static MailSettingsView toEmptyView(final boolean mailAvailable) {
    return new MailSettingsView(
        false,
        mailAvailable,
        null,
        null,
        null,
        null,
        false,
        null,
        null,
        null,
        0,
        null,
        null,
        null,
        null);
  }
}
