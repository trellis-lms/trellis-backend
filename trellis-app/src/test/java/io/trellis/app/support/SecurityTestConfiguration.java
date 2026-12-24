package io.trellis.app.support;

import io.trellis.app.PostgresTestcontainer;
import io.trellis.app.course.CourseApi;
import io.trellis.app.course.CourseFixtures;
import io.trellis.app.security.MutableClockTestConfig;
import io.trellis.app.security.RoleGrantApi;
import io.trellis.app.setup.MinioTestcontainer;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;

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
  ClassArchiveBlockersProbe.class
})
public class SecurityTestConfiguration {
  @Bean
  @Primary
  JwtDecoder testDecoder() throws Exception {
    return TestJwtIssuer.decoder();
  }

  @Bean
  HibernatePropertiesCustomizer captureSqlStatements() {
    return properties ->
        properties.put("hibernate.session_factory.statement_inspector", new SqlStatementCapture());
  }
}
