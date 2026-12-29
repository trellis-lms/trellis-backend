package io.trellis.identity.application.usecase.useradmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.UserAdminActionRepository;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.application.support.BreakGlassAccounts;
import java.time.Clock;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

class SetUserPasswordUseCaseTest {

  @Test
  void isRefusedWhilePasswordSignInIsOff() {
    // Given
    val settings = mock(AuthMethodSettingsRepository.class);
    when(settings.currentMethods()).thenReturn(new AuthMethods(false, true));
    val users = mock(UserRepository.class);
    val useCase =
        new SetUserPasswordUseCase(
            users,
            mock(UserSessionRepository.class),
            mock(PreviewSessionRepository.class),
            mock(UserAdminActionRepository.class),
            mock(PermissionHolders.class),
            new BreakGlassAccounts(List.of()),
            settings,
            mock(PasswordHasher.class),
            mock(ActionTokens.class),
            mock(UserMailSender.class),
            mock(IdentityProperties.class),
            mock(UserAdminQueries.class));

    // When
    val refusal =
        assertThrows(
            TrellisException.class,
            () ->
                useCase.execute(
                    RequestContext.system("test", Clock.systemUTC()),
                    1L,
                    "Temporary-password-1!",
                    "reason",
                    "key"));

    // Then
    assertEquals(IdentityErrorCode.AUTH_METHOD_DISABLED, refusal.errorCode());
    verifyNoInteractions(users);
  }
}
