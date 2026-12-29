package io.trellis.identity.infrastructure.persistence.mail;

import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.domain.mail.MailSettings;
import io.trellis.identity.domain.mail.MailTestOutcome;
import io.trellis.identity.domain.mail.SealedPassword;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaMailSettingsRepository implements MailSettingsRepository {
  private static final short SINGLETON = 1;

  private final MailSettingJpaRepository rows;

  @Override
  public Optional<MailSettings> find() {
    return rows.findById(SINGLETON).map(JpaMailSettingsRepository::settings);
  }

  @Override
  public boolean create(final MailSettings settings) {
    return rows.insertIfAbsent(row(settings)) == 1;
  }

  @Override
  public boolean update(final MailSettings settings, final long expectedVersion) {
    return rows.updateVersion(row(settings), expectedVersion) == 1;
  }

  @Override
  public void recordTest(
      final long version, final Instant testedAt, final MailTestOutcome outcome) {
    rows.recordTest(version, testedAt, outcome);
  }

  private static MailSettings settings(final MailSettingEntity row) {
    final SealedPassword password =
        row.getPasswordCiphertext() == null
            ? null
            : new SealedPassword(
                row.getPasswordKeyId(), row.getPasswordNonce(), row.getPasswordCiphertext());
    return new MailSettings(
        row.getHost(),
        row.getPort(),
        row.getSecurity(),
        row.getUsername(),
        password,
        row.getPasswordChangedAt(),
        row.getFromName(),
        row.getFromAddress(),
        row.getVersion(),
        row.getUpdatedAt(),
        row.getUpdatedBy(),
        row.getLastTestAt(),
        row.getLastTestOutcome());
  }

  private static MailSettingEntity row(final MailSettings settings) {
    final MailSettingEntity row = new MailSettingEntity();
    row.setId(SINGLETON);
    row.setHost(settings.host());
    row.setPort(settings.port());
    row.setSecurity(settings.security());
    row.setUsername(settings.username());
    if (settings.password() != null) {
      row.setPasswordKeyId(settings.password().keyId());
      row.setPasswordNonce(settings.password().nonce());
      row.setPasswordCiphertext(settings.password().ciphertext());
    }
    row.setPasswordChangedAt(settings.passwordChangedAt());
    row.setFromName(settings.fromName());
    row.setFromAddress(settings.fromAddress());
    row.setVersion(settings.version());
    row.setUpdatedAt(settings.updatedAt());
    row.setUpdatedBy(settings.updatedBy());
    row.setLastTestAt(settings.lastTestAt());
    row.setLastTestOutcome(settings.lastTestOutcome());
    return row;
  }
}
