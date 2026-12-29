package io.trellis.identity.application.usecase.registration;

import static io.trellis.identity.IdentityTestFixtures.NOW;
import static io.trellis.identity.IdentityTestFixtures.PROPERTIES;
import static io.trellis.identity.IdentityTestFixtures.anonymousContext;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.application.support.VerificationLinks;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class RegisterUseCaseTest {
  @Mock private UserRepository userRepository;

  @Mock private UserMailSender userMailSender;

  @Mock private PasswordHasher passwordHasher;

  @Mock private ActionTokens actionTokens;

  @Mock private AuthMethodSettingsRepository authMethodSettings;

  @Mock private MailServers mailServers;

  @Mock private ContestPendingRegistrationUseCase contestPendingRegistration;

  @Mock private NotifyRegisteredAccountUseCase notifyRegisteredAccount;

  @Mock private RateLimitEngine rateLimits;

  private RegisterUseCase registerUseCase;

  @BeforeEach
  void setUp() {
    when(authMethodSettings.currentMethods()).thenReturn(AuthMethods.DEFAULT);
    registerUseCase =
        new RegisterUseCase(
            passwordHasher,
            authMethodSettings,
            mailServers,
            userRepository,
            new CreatePendingAccountUseCase(
                userRepository, new VerificationLinks(actionTokens, userMailSender, PROPERTIES)),
            contestPendingRegistration,
            notifyRegisteredAccount,
            rateLimits);
  }

  @Test
  void rejectsRegistrationWhenPasswordMethodDisabled() {
    // Given
    when(authMethodSettings.currentMethods()).thenReturn(new AuthMethods(false, true));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                registerUseCase.execute(
                    anonymousContext(), "new@example.test", "password", "New User"));

    // Then
    assertEquals(IdentityErrorCode.AUTH_METHOD_DISABLED, failure.errorCode());
    verifyNoInteractions(
        userRepository, userMailSender, passwordHasher, actionTokens, notifyRegisteredAccount);
  }

  @Test
  void createsPendingUserAndSendsVerificationToken() {
    // Given
    val persistedUser =
        new User(
            42L,
            UserType.USER,
            "new@example.test",
            "New User",
            UserStatus.PENDING_VERIFICATION,
            null,
            NOW,
            NOW);
    when(userRepository.createUser(any(), eq("password-hash"))).thenReturn(persistedUser);
    when(passwordHasher.hash("password")).thenReturn("password-hash");
    when(actionTokens.issue(
            any(), eq(UserActionType.VERIFY_EMAIL), eq(PROPERTIES.verifyEmailTokenTtl()), eq(NOW)))
        .thenReturn(new SecretToken("raw-verification", "verification-hash"));

    // When
    val userId =
        registerUseCase.execute(
            anonymousContext(), "  NEW@Example.Test ", "password", "  New User  ");

    val createdUser = ArgumentCaptor.forClass(NewUser.class);

    // Then
    verify(userRepository).createUser(createdUser.capture(), eq("password-hash"));
    val user = createdUser.getValue();
    assertEquals("new@example.test", user.email());
    assertEquals("New User", user.displayName());
    assertEquals(UserStatus.PENDING_VERIFICATION, user.status());
    assertEquals(NOW, user.createdAt());
    assertEquals(Optional.of(persistedUser.id()), userId);
    verify(actionTokens)
        .issue(persistedUser, UserActionType.VERIFY_EMAIL, PROPERTIES.verifyEmailTokenTtl(), NOW);
    verify(userMailSender)
        .sendEmailVerification("new@example.test", "raw-verification", Locale.ENGLISH);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void knownAddressIsOnlyMailedWhetherSeenBeforeOrDuringTheInsert(final boolean lostRace) {
    // Given
    when(passwordHasher.hash("password")).thenReturn("password-hash");
    if (lostRace) {
      doThrow(new DuplicateKeyException("uq_users_email"))
          .when(userRepository)
          .createUser(any(), eq("password-hash"));
    } else {
      when(userRepository.userIdByEmail(EmailAddress.of("existing@example.test")))
          .thenReturn(Optional.of(7L));
    }
    when(rateLimits.consumeFailOpen(
            IdentityRateLimitPolicies.ACCOUNT_MAIL, "existing@example.test"))
        .thenReturn(Duration.ZERO);

    // When
    val userId =
        registerUseCase.execute(
            anonymousContext(), " Existing@example.test", "password", "Existing");

    // Then
    assertEquals(Optional.empty(), userId);
    verify(passwordHasher).hash("password");
    verify(contestPendingRegistration).execute(any(), eq(EmailAddress.of("existing@example.test")));
    verify(notifyRegisteredAccount).execute(any(), eq(EmailAddress.of("existing@example.test")));
    verifyNoInteractions(actionTokens, userMailSender);
  }

  @Test
  void knownAddressPastItsMailBudgetIsContestedButNotMailed() {
    // Given
    when(passwordHasher.hash("password")).thenReturn("password-hash");
    when(userRepository.userIdByEmail(any())).thenReturn(Optional.of(7L));
    when(rateLimits.consumeFailOpen(any(), any())).thenReturn(Duration.ofSeconds(30));

    // When
    val userId =
        registerUseCase.execute(
            anonymousContext(), "existing@example.test", "password", "Existing");

    // Then
    assertEquals(Optional.empty(), userId);
    verify(contestPendingRegistration).execute(any(), eq(EmailAddress.of("existing@example.test")));
    verifyNoInteractions(notifyRegisteredAccount, actionTokens, userMailSender);
  }
}
