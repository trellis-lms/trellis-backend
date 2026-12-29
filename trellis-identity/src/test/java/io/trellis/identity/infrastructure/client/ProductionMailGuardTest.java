package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.identity.IdentityProperties;
import java.net.URI;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

class ProductionMailGuardTest {
  @ParameterizedTest
  @CsvSource({
    "prod,smtp.example.test,https://app.example.test/verify-email,no-reply@example.test,true",
    "prod,${TRELLIS_SMTP_UNSET},https://app.example.test/verify-email,a@example.test,false",
    "prod,'',https://app.example.test/verify-email,no-reply@example.test,false",
    "prod,smtp.example.test,http://app.example.test/verify-email,no-reply@example.test,false",
    "prod,smtp.example.test,https://localhost:3000/verify-email,no-reply@example.test,false",
    "prod,smtp.example.test,https://127.0.0.1/verify-email,no-reply@example.test,false",
    "prod,smtp.example.test,/verify-email,no-reply@example.test,false",
    "prod,smtp.example.test,https://app.example.test/verify-email,no-reply,false",
    "prod,smtp.example.test,https://app.example.test/verify-email,no-reply@localhost,false",
    "dev,'',http://localhost:13000/verify-email,no-reply@example.test,true"
  })
  void productionRefusesSettingsThatWouldLoseOrBreakMail(
      final String profile,
      final String host,
      final String link,
      final String from,
      final boolean accepted) {
    // Given
    val environment =
        new MockEnvironment()
            .withProperty("spring.mail.host", host)
            .withProperty("spring.mail.username", "mailer")
            .withProperty("spring.mail.password", "fixture-only");
    environment.setActiveProfiles(profile);
    val guard =
        new ProductionMailGuard(environment, properties(link, "https://app.example.test", from));

    // When & Then
    if (accepted) {
      assertDoesNotThrow(guard::afterPropertiesSet);
    } else {
      assertThrows(RuntimeException.class, guard::afterPropertiesSet);
    }
  }

  @Test
  void productionRefusesAWebAddressNobodyCanOpen() {
    // Given
    val environment =
        new MockEnvironment()
            .withProperty("spring.mail.host", "smtp.example.test")
            .withProperty("spring.mail.username", "mailer")
            .withProperty("spring.mail.password", "fixture-only");
    environment.setActiveProfiles("prod");
    val guard =
        new ProductionMailGuard(
            environment,
            properties(
                "https://app.example.test/verify-email",
                "http://localhost:13000",
                "no-reply@example.test"));

    // When & Then
    assertThrows(IllegalStateException.class, guard::afterPropertiesSet);
  }

  private static IdentityProperties properties(
      final String verifyLink, final String webAddress, final String from) {
    return new IdentityProperties(
        null,
        null,
        null,
        null,
        10,
        List.of(),
        URI.create(verifyLink),
        URI.create(webAddress),
        from,
        List.of());
  }
}
