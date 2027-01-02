package io.trellis.app.support;

import io.trellis.app.PostgresTestcontainer;
import io.trellis.app.course.CourseApi;
import io.trellis.app.course.CourseFixtures;
import io.trellis.app.security.MutableClockTestConfig;
import io.trellis.app.security.RoleGrantApi;
import io.trellis.app.setup.MinioTestcontainer;
import java.io.IOException;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistrar;

@TestConfiguration(proxyBeanMethods = false)
@Import({
  PostgresTestcontainer.class,
  MinioTestcontainer.class,
  MutableClockTestConfig.class,
  TestApiClient.class,
  IdentityFixtures.class,
  IdentityApi.class,
  IdentityRegistrationFixtures.class,
  MailWorkerFixture.class,
  AuditProbe.class,
  AuditFixtures.class,
  RoleFixtures.class,
  UserAdminApi.class,
  CourseFixtures.class,
  CourseApi.class,
  RoleGrantApi.class,
  ClassArchiveBlockersProbe.class,
  GoogleApi.class
})
public class SecurityTestConfiguration {
  @Bean
  @Primary
  JwtDecoder testDecoder() throws Exception {
    return TestJwtIssuer.decoder();
  }

  @Bean(destroyMethod = "close")
  FakeGoogle fakeGoogle() throws IOException {
    return new FakeGoogle();
  }

  /** Google sign-in is configured against the fake provider; no test reaches the real one. */
  @Bean
  DynamicPropertyRegistrar fakeGoogleProperties(final FakeGoogle google) {
    return registry -> {
      registry.add("trellis.identity.google.client-id", () -> FakeGoogle.CLIENT_ID);
      registry.add("trellis.identity.google.client-secret", () -> FakeGoogle.CLIENT_SECRET);
      registry.add("trellis.identity.google.redirect-uris", () -> FakeGoogle.REDIRECT_URI);
      registry.add("trellis.identity.google.authorization-uri", () -> google.uri("/authorize"));
      registry.add("trellis.identity.google.token-uri", () -> google.uri("/token"));
      registry.add("trellis.identity.google.jwk-set-uri", () -> google.uri("/certs"));
    };
  }

  @Bean(destroyMethod = "close")
  FakeAiProvider fakeAiProvider() throws IOException {
    return new FakeAiProvider();
  }

  /** "Test" of a translation key calls the fake; no test reaches a real provider. */
  @Bean
  DynamicPropertyRegistrar fakeAiProviderProperties(final FakeAiProvider provider) {
    return registry -> registry.add("trellis.video.translation-providers.test-url", provider::url);
  }

  @Bean(destroyMethod = "close")
  FakeWiktionary fakeWiktionary() throws IOException {
    return new FakeWiktionary();
  }

  /** Tapped words are looked up in recorded pages; no test reaches Wiktionary. */
  @Bean
  DynamicPropertyRegistrar fakeWiktionaryProperties(final FakeWiktionary wiktionary) {
    return registry -> registry.add("trellis.dictionary.wiktionary.base-url", wiktionary::url);
  }

  @Bean
  HibernatePropertiesCustomizer captureSqlStatements() {
    return properties ->
        properties.put("hibernate.session_factory.statement_inspector", new SqlStatementCapture());
  }
}
