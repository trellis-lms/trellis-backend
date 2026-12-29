package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.setup.SetupProperties;
import io.trellis.identity.GoogleSignInProperties;
import io.trellis.identity.infrastructure.messaging.IdentityMailWorker;
import io.trellis.platform.events.ConditionalOnEventConsumers;
import io.trellis.platform.events.ConditionalOnOutboxRelay;
import io.trellis.platform.web.security.ClientQuotaTopologyGuard;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.env.MockEnvironment;

class ConfigurationProfilesTest {
  @ParameterizedTest
  @CsvSource({
    "dev,db.changelog-dev.yaml,memory",
    "test,db.changelog-test.yaml,memory",
    "prod,db.changelog-prod.yaml,redis"
  })
  void environmentOverridesImportedDefaults(
      final String profile, final String changelog, final String store) {
    // When
    val environment = environment(profile);

    // Then
    assertTrue(environment.getRequiredProperty("spring.liquibase.change-log").endsWith(changelog));
    assertEquals(store, environment.getProperty("trellis.rate-limit.store"));
    assertEquals("validate", environment.getProperty("spring.jpa.hibernate.ddl-auto"));
    assertEquals(
        "1/PT1M,3/PT1H",
        environment.getProperty("trellis.rate-limit.policies.identity-account-mail"));
    assertFalse(environment.getProperty("spring.jpa.open-in-view", Boolean.class));
    if (profile.equals("test")) {
      assertFalse(environment.containsProperty("spring.datasource.url"));
    }
    if (profile.equals("prod")) {
      // Inspect raw placeholders so the test needs no production secrets.
      assertEquals(
          "${TRELLIS_DB_PASSWORD}",
          environment.getPropertySources().stream()
              .filter(source -> source.getName().contains("application-prod.yml"))
              .map(source -> source.getProperty("spring.datasource.password"))
              .filter(Objects::nonNull)
              .findFirst()
              .orElseThrow());
    }
  }

  @Test
  void aMailOutageCannotFailTheProbesThatRestartOrDrainTheServer() {
    // When
    val environment = environment("prod");

    // Then
    val group = "management.endpoint.health.group.";
    assertEquals("livenessState", environment.getProperty(group + "liveness.include"));
    assertEquals("readinessState,db", environment.getProperty(group + "readiness.include"));
  }

  @Test
  void productionMailNeedsTlsAndNeverWaitsForeverOnTheServer() {
    // When
    val environment = environment("prod");

    // Then
    val smtp = "spring.mail.properties.mail.smtp.";
    assertEquals("true", environment.getProperty(smtp + "starttls.required"));
    for (val timeout : List.of("connectiontimeout", "timeout", "writetimeout")) {
      assertTrue(environment.getProperty(smtp + timeout, Integer.class, 0) > 0, timeout);
    }
  }

  @ParameterizedTest
  @CsvSource({
    "classes,TRELLIS_FEATURE_CLASSES",
    "exams,TRELLIS_FEATURE_EXAMS",
    "my-learning,TRELLIS_FEATURE_MY_LEARNING"
  })
  void areaSwitchesAreOnUntilTheEnvironmentClosesThem(final String area, final String variable) {
    // Given
    val key = "trellis.features." + area + ".enabled";

    // When & Then
    assertEquals("true", environment("prod").getProperty(key));
    assertEquals("false", environment("prod", Map.of(variable, "false")).getProperty(key));
  }

  @ParameterizedTest
  @ValueSource(strings = {"true", "false"})
  void productionSchemaChangesOnlyInTheSetupJob(final String setup) {
    // Given
    val environment = environment("prod");
    environment
        .getPropertySources()
        .addFirst(new MapPropertySource("deployment", Map.of("trellis.setup.enabled", setup)));

    // When & Then
    assertEquals(setup, environment.getProperty("spring.liquibase.enabled"));
  }

  @ParameterizedTest
  @CsvSource({"true,0", "false,15s"})
  void setupJobRunsWithoutAStatementTimeout(final String setup, final String timeout) {
    // Given
    val environment = environment("prod", Map.of("trellis.setup.enabled", setup));

    // When & Then
    assertEquals(
        "SET statement_timeout = '" + timeout + "'",
        environment.getProperty("spring.datasource.hikari.connection-init-sql"));
  }

  @ParameterizedTest
  @CsvSource({
    "prod,'',true,true",
    "prod,10.0.0.0/8,true,false",
    "prod,'',false,false",
    "dev,'',true,false"
  })
  void productionNeedsTrustedProxiesForTheClientQuota(
      final String profile,
      final String trustedProxies,
      final boolean quotaEnabled,
      final boolean refused) {
    // Given
    val environment = new MockEnvironment();
    environment.setActiveProfiles(profile);
    val guard = new ClientQuotaTopologyGuard(environment, quotaEnabled, trustedProxies);

    // When & Then
    if (refused) {
      assertThrows(IllegalStateException.class, guard::afterPropertiesSet);
    } else {
      assertDoesNotThrow(guard::afterPropertiesSet);
    }
  }

  @Test
  void productionStartsWithoutAnIssuerWhenExternalJwtsAreSwitchedOff() {
    // Given
    val off = environment("prod", Map.of("TRELLIS_EXTERNAL_JWT_ENABLED", "false"));
    val byDefault = environment("prod");

    // Then
    assertEquals("false", off.getProperty("trellis.security.external-jwt.enabled"));
    assertEquals("", off.getProperty("trellis.security.issuer-uri"));
    assertEquals("", off.getProperty("trellis.security.audiences"));
    assertEquals("true", byDefault.getProperty("trellis.security.external-jwt.enabled"));
  }

  @ParameterizedTest
  @CsvSource({
    "'','','',true",
    "'','',https://app.example.test/api/auth/oauth,true",
    "client,secret,https://app.example.test/api/auth/oauth,true",
    "client,'',https://app.example.test/api/auth/oauth,false",
    "'',secret,https://app.example.test/api/auth/oauth,false",
    "client,secret,'',false"
  })
  void googleClientIsConfiguredWhollyOrNotAtAll(
      final String clientId,
      final String clientSecret,
      final String redirectUri,
      final boolean accepted) {
    // Given
    val redirects = redirectUri.isEmpty() ? List.<String>of() : List.of(redirectUri);
    val properties =
        new GoogleSignInProperties(
            clientId,
            clientSecret,
            redirects,
            "https://accounts.google.com",
            null,
            null,
            null,
            null,
            null);

    // Then
    if (accepted) {
      assertDoesNotThrow(properties::afterPropertiesSet);
    } else {
      assertThrows(IllegalStateException.class, properties::afterPropertiesSet);
    }
  }

  @Test
  void setupJobStartsNoRelayConsumerOrMailWorker() {
    new ApplicationContextRunner()
        .withUserConfiguration(WorkerFixtures.class, IdentityMailWorker.class)
        .withPropertyValues("trellis.setup.enabled=true")
        .run(
            context -> {
              assertNull(context.getStartupFailure());
              assertFalse(context.containsBean("relay"));
              assertFalse(context.containsBean("consumers"));
              assertEquals(0, context.getBeanNamesForType(IdentityMailWorker.class).length);
            });
  }

  @Test
  void servingAppStartsTheRelayAndConsumers() {
    new ApplicationContextRunner()
        .withUserConfiguration(WorkerFixtures.class)
        .run(
            context -> {
              assertTrue(context.containsBean("relay"));
              assertTrue(context.containsBean("consumers"));
            });
  }

  @ParameterizedTest
  @CsvSource({"true,true", "FALSE,true", "1,false", "0,false", "yes,false", "'',false"})
  void setupSwitchAcceptsOnlyTrueOrFalse(final String value, final boolean accepted) {
    new ApplicationContextRunner()
        .withInitializer(
            context ->
                context
                    .getBeanFactory()
                    .setConversionService(ApplicationConversionService.getSharedInstance()))
        .withUserConfiguration(SetupProperties.class)
        .withPropertyValues("trellis.setup.enabled=" + value)
        .run(context -> assertEquals(accepted, context.getStartupFailure() == null));
  }

  @Configuration(proxyBeanMethods = false)
  static class WorkerFixtures {
    @Bean
    @ConditionalOnOutboxRelay
    Object relay() {
      return new Object();
    }

    @Bean
    @ConditionalOnEventConsumers
    Object consumers() {
      return new Object();
    }
  }

  private StandardEnvironment environment(final String profiles) {
    return environment(profiles, Map.of());
  }

  private StandardEnvironment environment(
      final String profiles, final Map<String, Object> deployment) {
    val environment = new StandardEnvironment();
    environment
        .getPropertySources()
        .addFirst(
            new MapPropertySource("test-profiles", Map.of("spring.profiles.active", profiles)));
    // Config data activation reads these while it loads, so they must be present before it runs.
    environment
        .getPropertySources()
        .addFirst(new MapPropertySource("deployment-values", deployment));
    ConfigDataEnvironmentPostProcessor.applyTo(environment);
    return environment;
  }
}
