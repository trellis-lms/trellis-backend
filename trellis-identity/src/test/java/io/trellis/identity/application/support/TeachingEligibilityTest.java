package io.trellis.identity.application.support;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.TeachingAccess;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TeachingEligibilityTest {
  private final UserRepository users = mock(UserRepository.class);
  private final TeachingEligibility eligibility =
      new TeachingEligibility(
          users,
          mock(TeachingAccess.class),
          mock(RoleGrantStore.class),
          mock(AuthMethodSettingsRepository.class));

  @ParameterizedTest
  @CsvSource({"SERVICE,ACTIVE", "USER,DISABLED", "USER,PENDING_VERIFICATION"})
  void onlyAnActivePersonAccountMayAsk(final UserType type, final UserStatus status) {
    // Given
    val user = mock(User.class);
    when(user.type()).thenReturn(type);
    when(user.status()).thenReturn(status);
    when(users.userById(7L)).thenReturn(Optional.of(user));
    val context =
        RequestContext.system("test", Clock.systemUTC())
            .withActor(new Actor.UserActor("7", Set.of(), Set.of()));

    // When, then
    assertThrows(ForbiddenException.class, () -> eligibility.of(context));
  }
}
