package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.identity.IdentityProperties;
import io.trellis.identity.MailServerProperties;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

class ProductionMailGuardTest {
  private static final String WEB = "https://app.example.test";

  @ParameterizedTest
  @CsvSource({
    "prod,https://app.example.test/verify-email,https://app.example.test,false,false,true",
    "prod,http://app.example.test/verify-email,https://app.example.test,false,false,false",
    "prod,https://localhost:3000/verify-email,https://app.example.test,false,false,false",
    "prod,https://127.0.0.1/verify-email,https://app.example.test,false,false,false",
    "prod,/verify-email,https://app.example.test,false,false,false",
    "prod,https://app.example.test/verify-email,http://localhost:13000,false,false,false",
    "prod,https://app.example.test/verify-email,https://app.example.test,true,false,false",
    "prod,https://app.example.test/verify-email,https://app.example.test,false,true,false",
    "dev,http://localhost:13000/verify-email,http://localhost:13000,true,true,true"
  })
  void productionRefusesBrokenLinksAndRelaxedServerRules(
      final String profile,
      final String verifyLink,
      final String webAddress,
      final boolean localServer,
      final boolean plaintext,
      final boolean accepted) {
    // Given
    final MockEnvironment environment = new MockEnvironment();
    environment.setActiveProfiles(profile);
    final ProductionMailGuard guard =
        new ProductionMailGuard(
            environment,
            new IdentityProperties(
                null,
                null,
                null,
                null,
                10,
                List.of(),
                URI.create(verifyLink),
                URI.create(webAddress),
                List.of()),
            new MailServerProperties(localServer, plaintext, "", 1025, "no-reply@example.test"));

    // When & Then
    if (accepted) {
      assertDoesNotThrow(guard::afterPropertiesSet);
    } else {
      assertThrows(IllegalStateException.class, guard::afterPropertiesSet);
    }
  }
}
