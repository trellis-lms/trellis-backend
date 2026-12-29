package io.trellis.identity.application.port;

import io.trellis.identity.domain.mail.MailSettings;
import io.trellis.identity.domain.mail.MailTestOutcome;
import java.time.Instant;
import java.util.Optional;

public interface MailSettingsRepository {
  Optional<MailSettings> find();

  /** False, changing nothing, when a setting already exists. */
  boolean create(MailSettings settings);

  /** False, changing nothing, when the stored version is no longer {@code expectedVersion}. */
  boolean update(MailSettings settings, long expectedVersion);

  /** Keeps the version: a test changes no setting. */
  void recordTest(long version, Instant testedAt, MailTestOutcome outcome);
}
