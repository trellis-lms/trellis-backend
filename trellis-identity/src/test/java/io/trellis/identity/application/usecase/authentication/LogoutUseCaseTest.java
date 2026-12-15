package io.trellis.identity.application.usecase.authentication;

import static io.trellis.identity.IdentityTestFixtures.NOW;
import static io.trellis.identity.IdentityTestFixtures.anonymousContext;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.domain.token.TokenType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseTest {
  @Mock private UserSessionRepository userSessionRepository;

  @Mock private PreviewSessionRepository previewSessionRepository;

  @Mock private TokenCodec tokenCodec;

  private LogoutUseCase logoutUseCase;

  @BeforeEach
  void setUp() {
    logoutUseCase = new LogoutUseCase(userSessionRepository, previewSessionRepository, tokenCodec);
  }

  @Test
  void revokesRefreshTokenAtRequestTime() {
    // Given
    when(tokenCodec.isType("refresh", TokenType.REFRESH)).thenReturn(true);
    when(tokenCodec.hash("refresh")).thenReturn("refresh-hash");

    // When
    logoutUseCase.execute(anonymousContext(), "refresh");

    // Then
    verify(userSessionRepository).endSessionByRefreshToken("refresh-hash", NOW);
  }

  @Test
  void ignoresTokenFromAnotherFamily() {
    // Given
    when(tokenCodec.isType("access", TokenType.REFRESH)).thenReturn(false);

    // When
    logoutUseCase.execute(anonymousContext(), "access");

    // Then
    verify(tokenCodec, never()).hash("access");
    verifyNoInteractions(userSessionRepository);
  }
}
