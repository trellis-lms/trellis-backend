package io.trellis.identity.application.support;

import io.trellis.identity.api.UserDisplayNames;
import io.trellis.identity.application.mapper.MailSettingsMapper;
import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.application.view.MailSettingsView;
import io.trellis.identity.domain.mail.MailSettings;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reads the stored setting as its view, with the name of who saved it. */
@Component
@RequiredArgsConstructor
public class MailSettingsViews {
  private final MailSettingsRepository settings;
  private final MailServers servers;
  private final UserDisplayNames displayNames;

  public MailSettingsView current() {
    return settings
        .find()
        .map(this::view)
        .orElseGet(() -> MailSettingsMapper.toEmptyView(servers.isMailAvailable()));
  }

  private MailSettingsView view(final MailSettings stored) {
    final String updatedByName =
        stored.updatedBy() == null
            ? null
            : displayNames.namesOf(List.of(stored.updatedBy())).get(stored.updatedBy());
    return MailSettingsMapper.toView(stored, updatedByName);
  }
}
