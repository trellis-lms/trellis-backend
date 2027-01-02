package io.trellis.app.config;

import io.trellis.app.error.AppMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Stops a {@code prod} start that lacks a required setting, and names all of them at once, instead
 * of one by one inside unrelated bean errors. Whether the mail links are usable belongs to
 * identity's {@code ProductionMailGuard}; the mail server is set in the admin screens.
 */
public final class ProductionSettingsCheck implements EnvironmentPostProcessor, Ordered {
  private static final String PRODUCTION_PROFILE = "prod";
  private static final String UNRESOLVED = "${";

  private static final String TRANSPORT_PROPERTY = "trellis.events.transport";
  private static final String KAFKA = "kafka";
  private static final String VIDEO_FLAG = "trellis.features.video-transcripts.enabled";
  private static final String TRANSLATION_TEST_URL_PROPERTY =
      "trellis.video.translation-providers.test-url";
  private static final String USER_AGENT_PROPERTY = "trellis.dictionary.wiktionary.user-agent";
  // An email address or a web address with a dot in its host.
  private static final Pattern CONTACT =
      Pattern.compile("[^\\s@()]+@[^\\s@()]+\\.[a-zA-Z]{2,}|https?://[^\\s/()]+\\.[a-zA-Z]{2,}");

  /** A property and the environment variable {@code application-prod.yml} fills it from. */
  private record Setting(String property, String variable) {}

  private static final Setting BROKER =
      new Setting("spring.kafka.bootstrap-servers", "TRELLIS_KAFKA_BOOTSTRAP");
  private static final Setting WORKER_KEY =
      new Setting("trellis.security.internal-key", "TRELLIS_INTERNAL_KEY");

  private static final List<Setting> REQUIRED =
      List.of(
          new Setting("spring.datasource.url", "TRELLIS_DB_URL"),
          new Setting("spring.datasource.username", "TRELLIS_DB_USER"),
          new Setting("spring.datasource.password", "TRELLIS_DB_PASSWORD"),
          new Setting(TRANSPORT_PROPERTY, "TRELLIS_EVENTS_TRANSPORT"),
          new Setting("trellis.rate-limit.redis.uri", "TRELLIS_REDIS_URI"),
          new Setting("trellis.rate-limit.namespace", "TRELLIS_RATE_LIMIT_NAMESPACE"),
          new Setting("trellis.rate-limit.key-secret", "TRELLIS_RATE_LIMIT_KEY_SECRET"),
          new Setting("trellis.pagination.cursor-secret", "TRELLIS_CURSOR_SECRET"),
          new Setting("trellis.assessment.answer-key.keys", "TRELLIS_ASSESSMENT_ANSWER_KEYS"),
          new Setting("trellis.assessment.exam-device.pepper", "TRELLIS_ASSESSMENT_DEVICE_PEPPER"),
          new Setting(
              "trellis.video.caption-sources.encryption-keys",
              "TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS"),
          new Setting(
              "trellis.identity.mail.encryption-key", "TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY"),
          new Setting("trellis.identity.verify-email-uri", "TRELLIS_IDENTITY_VERIFY_EMAIL_URI"),
          new Setting("trellis.identity.web-uri", "TRELLIS_IDENTITY_WEB_URI"),
          new Setting(USER_AGENT_PROPERTY, "TRELLIS_WIKTIONARY_USER_AGENT"));

  @Override
  public void postProcessEnvironment(
      final ConfigurableEnvironment environment, final SpringApplication application) {
    if (!environment.matchesProfiles(PRODUCTION_PROFILE)) {
      return;
    }
    final boolean kafka = KAFKA.equalsIgnoreCase(read(environment, TRANSPORT_PROPERTY));
    final boolean video = Boolean.parseBoolean(read(environment, VIDEO_FLAG));
    final List<Setting> required = new ArrayList<>(REQUIRED);
    if (kafka) {
      required.add(BROKER);
    }
    if (video) {
      // The workers answer the backend with it.
      required.add(WORKER_KEY);
    }
    final List<String> missing =
        required.stream()
            .filter(setting -> isMissing(environment, setting.property()))
            .map(Setting::variable)
            .toList();
    if (!missing.isEmpty()) {
      throw new IllegalStateException(
          AppMessages.PRODUCTION_SETTINGS_MISSING.formatted(String.join(", ", missing)));
    }
    if (!CONTACT.matcher(read(environment, USER_AGENT_PROPERTY)).find()) {
      throw new IllegalStateException(AppMessages.PRODUCTION_WIKTIONARY_CONTACT);
    }
    if (video && !kafka) {
      throw new IllegalStateException(AppMessages.PRODUCTION_VIDEO_NEEDS_KAFKA);
    }
    if (!read(environment, TRANSLATION_TEST_URL_PROPERTY).isBlank()) {
      throw new IllegalStateException(AppMessages.PRODUCTION_TRANSLATION_TEST_URL);
    }
  }

  /** After the configuration files are read, which is what makes the profile known. */
  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }

  private static boolean isMissing(
      final ConfigurableEnvironment environment, final String property) {
    final String value = read(environment, property);
    return value.isBlank() || value.contains(UNRESOLVED);
  }

  /** Blank for a property that is absent or a placeholder without a value and without a default. */
  private static String read(final ConfigurableEnvironment environment, final String property) {
    try {
      return environment.getProperty(property, "");
    } catch (IllegalArgumentException unresolved) {
      return "";
    }
  }
}
