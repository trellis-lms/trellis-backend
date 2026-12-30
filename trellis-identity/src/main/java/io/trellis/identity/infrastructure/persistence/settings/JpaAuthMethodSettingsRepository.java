package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.domain.settings.AuthMethodSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** JPA adapter for {@link AuthMethodSettingsRepository}. */
@Repository
@RequiredArgsConstructor
class JpaAuthMethodSettingsRepository implements AuthMethodSettingsRepository {
  private final AuthMethodSettingJpaRepository settings;
  private final AuthMethodSettingHistoryJpaRepository history;

  @Override
  public AuthMethods currentMethods() {
    return settings
        .findSingleton()
        .map(row -> new AuthMethods(row.isPasswordEnabled(), row.isGoogleEnabled()))
        .orElse(AuthMethods.DEFAULT);
  }

  @Override
  public AuthMethodSettings load() {
    return settings
        .findSingleton()
        .map(JpaAuthMethodSettingsRepository::toDomain)
        .orElseThrow(() -> new IllegalStateException(IdentityMessages.AUTH_METHOD_SETTING_MISSING));
  }

  @Override
  public boolean update(
      final AuthMethodSettings next, final long expectedRevision, final String reason) {
    final int updated =
        settings.updateIfVersionMatches(
            next.passwordEnabled(),
            next.googleEnabled(),
            next.selfTeachingEnabled(),
            next.updatedAt(),
            next.updatedBy(),
            next.revision(),
            expectedRevision);
    if (updated == 0) {
      return false;
    }
    history.append(
        next.revision(),
        next.passwordEnabled(),
        next.googleEnabled(),
        next.selfTeachingEnabled(),
        reason,
        next.updatedBy(),
        next.updatedAt());
    return true;
  }

  private static AuthMethodSettings toDomain(final AuthMethodSettingEntity row) {
    return new AuthMethodSettings(
        row.isPasswordEnabled(),
        row.isGoogleEnabled(),
        row.isSelfTeachingEnabled(),
        row.getVersion(),
        row.getUpdatedAt(),
        row.getUpdatedBy());
  }
}
