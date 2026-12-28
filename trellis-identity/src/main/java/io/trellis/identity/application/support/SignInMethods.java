package io.trellis.identity.application.support;

import io.trellis.identity.api.UsableSignInMethods;
import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.AuthProviderReadiness;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The one rule that combines the administrator's switches with what is configured. */
@Component
@RequiredArgsConstructor
public class SignInMethods implements UsableSignInMethods {
  private final AuthMethodSettingsRepository authMethodSettings;
  private final AuthProviderReadiness providerReadiness;

  public enum GoogleAvailability {
    AVAILABLE,
    SWITCHED_OFF,
    NOT_CONFIGURED
  }

  @Override
  public AuthMethods usableMethods() {
    final AuthMethods switches = authMethodSettings.currentMethods();
    final boolean google = googleAvailability(switches) == GoogleAvailability.AVAILABLE;
    return new AuthMethods(switches.password(), google);
  }

  public GoogleAvailability googleAvailability() {
    return googleAvailability(authMethodSettings.currentMethods());
  }

  private GoogleAvailability googleAvailability(final AuthMethods switches) {
    if (!switches.google()) {
      return GoogleAvailability.SWITCHED_OFF;
    }
    return providerReadiness.isGoogleConfigured()
        ? GoogleAvailability.AVAILABLE
        : GoogleAvailability.NOT_CONFIGURED;
  }
}
