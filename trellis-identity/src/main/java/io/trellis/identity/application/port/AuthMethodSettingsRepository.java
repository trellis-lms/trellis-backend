package io.trellis.identity.application.port;

import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.domain.settings.AuthMethodSettings;

/** Persistence port for platform sign-in method toggles. */
public interface AuthMethodSettingsRepository {

  AuthMethods currentMethods();

  AuthMethodSettings load();

  boolean update(AuthMethodSettings next, long expectedRevision, String reason);
}
