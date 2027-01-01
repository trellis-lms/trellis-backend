package io.trellis.app.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.error.AppMessages;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class ProductionSettingsCheckTest {
  private static final List<String> REQUIRED =
      List.of(
          "TRELLIS_DB_URL",
          "TRELLIS_DB_USER",
          "TRELLIS_DB_PASSWORD",
          "TRELLIS_EVENTS_TRANSPORT",
          "TRELLIS_REDIS_URI",
          "TRELLIS_RATE_LIMIT_NAMESPACE",
          "TRELLIS_RATE_LIMIT_KEY_SECRET",
          "TRELLIS_CURSOR_SECRET",
          "TRELLIS_ASSESSMENT_ANSWER_KEYS",
          "TRELLIS_ASSESSMENT_DEVICE_PEPPER",
          "TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS",
          "TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY",
          "TRELLIS_IDENTITY_VERIFY_EMAIL_URI",
          "TRELLIS_IDENTITY_WEB_URI",
          "TRELLIS_WIKTIONARY_USER_AGENT");

  @Test
  void startsWithEveryRequiredSetting() {
    assertDoesNotThrow(() -> check("prod", complete()));
  }

  @Test
  void namesEachMissingSettingAndAllOfThemAtOnce() {
    for (final String variable : REQUIRED) {
      final Map<String, Object> values = complete();
      values.remove(variable);

      final IllegalStateException refused =
          assertThrows(IllegalStateException.class, () -> check("prod", values), variable);

      assertTrue(refused.getMessage().endsWith(": " + variable), refused.getMessage());
    }
    final IllegalStateException refused =
        assertThrows(IllegalStateException.class, () -> check("prod", new HashMap<>()));
    assertTrue(refused.getMessage().contains(String.join(", ", REQUIRED.subList(0, 3))));
  }

  @Test
  void videoStudyNeedsTheBrokerAndTheWorkersKey() {
    final Map<String, Object> values = complete();
    values.put("TRELLIS_FEATURE_VIDEO_TRANSCRIPTS", "true");
    values.put("TRELLIS_EVENTS_TRANSPORT", "inmemory");
    values.put("TRELLIS_INTERNAL_KEY", "value");

    final IllegalStateException inMemory =
        assertThrows(IllegalStateException.class, () -> check("prod", values));
    assertEquals(AppMessages.PRODUCTION_VIDEO_NEEDS_KAFKA, inMemory.getMessage());

    values.put("TRELLIS_EVENTS_TRANSPORT", "kafka");
    values.remove("TRELLIS_INTERNAL_KEY");

    final IllegalStateException incomplete =
        assertThrows(IllegalStateException.class, () -> check("prod", values));
    assertTrue(
        incomplete.getMessage().endsWith(": TRELLIS_KAFKA_BOOTSTRAP, TRELLIS_INTERNAL_KEY"),
        incomplete.getMessage());

    values.put("TRELLIS_KAFKA_BOOTSTRAP", "kafka:29092");
    values.put("TRELLIS_INTERNAL_KEY", "value");
    assertDoesNotThrow(() -> check("prod", values));
  }

  @Test
  void theNameGivenToWiktionaryMustSayHowToReachUs() {
    final Map<String, Object> values = complete();
    for (final String nameless : List.of("TrellisLMS/1.0", "TrellisLMS/1.0 (+http://localhost)")) {
      values.put("TRELLIS_WIKTIONARY_USER_AGENT", nameless);

      final IllegalStateException refused =
          assertThrows(IllegalStateException.class, () -> check("prod", values), nameless);

      assertEquals(AppMessages.PRODUCTION_WIKTIONARY_CONTACT, refused.getMessage());
    }
    values.put("TRELLIS_WIKTIONARY_USER_AGENT", "TrellisLMS/1.0 (+https://example.test)");
    assertDoesNotThrow(() -> check("prod", values));
  }

  @Test
  void leavesOtherProfilesAlone() {
    assertDoesNotThrow(() -> check("dev", new HashMap<>()));
  }

  /** The example env file of the deployment must name everything the check asks for. */
  @Test
  void theProductionExampleNamesEveryRequiredSetting() throws Exception {
    final String example = Files.readString(Path.of("../build-logic/deploy/.env.example"));
    final String compose = Files.readString(Path.of("../build-logic/deploy/compose.prod.yml"));
    final List<String> wanted = new ArrayList<>(REQUIRED);
    wanted.add("TRELLIS_KAFKA_BOOTSTRAP");
    wanted.add("TRELLIS_INTERNAL_KEY");
    for (final String variable : wanted) {
      final boolean named =
          Pattern.compile("(?m)^" + variable + "=").matcher(example).find()
              || compose.contains("  " + variable + ": ");
      assertTrue(named, variable);
    }
  }

  private static Map<String, Object> complete() {
    final Map<String, Object> values = new HashMap<>();
    REQUIRED.forEach(variable -> values.put(variable, "value"));
    values.put("TRELLIS_WIKTIONARY_USER_AGENT", "Test/1.0 (ops@example.test)");
    return values;
  }

  private static void check(final String profile, final Map<String, Object> deployment) {
    final StandardEnvironment environment = new StandardEnvironment();
    // The machine running the test must not supply a setting.
    environment
        .getPropertySources()
        .remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
    final Map<String, Object> values = new HashMap<>(deployment);
    values.put("spring.profiles.active", profile);
    environment.getPropertySources().addFirst(new MapPropertySource("deployment", values));
    ConfigDataEnvironmentPostProcessor.applyTo(environment);
    new ProductionSettingsCheck().postProcessEnvironment(environment, new SpringApplication());
  }
}
