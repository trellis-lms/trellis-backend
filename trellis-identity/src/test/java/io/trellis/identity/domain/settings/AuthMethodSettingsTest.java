package io.trellis.identity.domain.settings;

import static io.trellis.identity.IdentityTestFixtures.NOW;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.api.error.IdentityErrorCode;
import lombok.val;
import org.junit.jupiter.api.Test;

class AuthMethodSettingsTest {

  @Test
  void refusesDisablingEveryMethod() {
    // Given
    val change = settings(false, false);

    // When
    val failure = assertThrows(TrellisException.class, () -> change.requireSignInPossible(true));

    // Then
    assertEquals(IdentityErrorCode.AUTH_LAST_METHOD_REQUIRED, failure.errorCode());
  }

  @Test
  void refusesDisablingPasswordEvenWithGoogleConfigured() {
    // Given
    val change = settings(false, true);

    // When
    val failure = assertThrows(TrellisException.class, () -> change.requireSignInPossible(true));

    // Then
    assertEquals(IdentityErrorCode.AUTH_PASSWORD_REQUIRED, failure.errorCode());
  }

  @Test
  void refusesEnablingGoogleBeforeTheProviderIsConfigured() {
    // Given
    val change = settings(true, true);

    // When
    val failure = assertThrows(TrellisException.class, () -> change.requireSignInPossible(false));

    // Then
    assertEquals(IdentityErrorCode.AUTH_PROVIDER_NOT_CONFIGURED, failure.errorCode());
  }

  @Test
  void acceptsPasswordWithConfiguredGoogle() {
    // Given
    val change = settings(true, true);

    // When & Then
    assertDoesNotThrow(() -> change.requireSignInPossible(true));
  }

  private static AuthMethodSettings settings(final boolean password, final boolean google) {
    return new AuthMethodSettings(password, google, true, 2, NOW, "admin");
  }
}
