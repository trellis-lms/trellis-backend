package io.trellis.app.identity;

import static io.trellis.app.support.IdentityFixtures.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SecurityTestContext
@MockitoSpyBean(types = PasswordHasher.class)
@RequiredArgsConstructor
class PasswordHashUpgradeTest {
  @LocalServerPort private int port;

  private final IdentityFixtures fixtures;
  private final IdentityApi api;
  private final UserRepository users;
  private final Clock clock;
  private final PasswordHasher passwordHasher;

  @Test
  void shouldStoreAHashOfTheConfiguredCostWhenAnOlderCostSignsIn() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    storeHash(userId, new BCryptPasswordEncoder(12).encode(PASSWORD));

    // When
    val response = api.login(port, email, PASSWORD);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode());
    val storedHash = storedHash(email);
    assertTrue(storedHash.startsWith("$2a$10$"));
    assertTrue(new BCryptPasswordEncoder().matches(PASSWORD, storedHash));
  }

  @Test
  void shouldSignInAndKeepTheOldHashWhenNoHashingSlotIsFree() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val oldHash = new BCryptPasswordEncoder(12).encode(PASSWORD);
    storeHash(userId, oldHash);
    doReturn(Optional.empty()).when(passwordHasher).tryHash(PASSWORD);

    // When
    val response = api.login(port, email, PASSWORD);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode());
    assertEquals(oldHash, storedHash(email));
  }

  private void storeHash(final Long userId, final String hash) {
    fixtures.tx().executeWithoutResult(tx -> users.changePassword(userId, hash, clock.instant()));
  }

  private String storedHash(final String email) {
    return users.credentialsByEmail(EmailAddress.of(email)).orElseThrow().passwordHash();
  }
}
