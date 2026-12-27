package io.trellis.platform.web.security;

import io.trellis.platform.security.SecurityAutoConfiguration;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import io.trellis.platform.web.WebAutoConfiguration;
import java.time.Clock;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/**
 * HTTP edge of security: the two filter chains, the JWT decoder bean and the mapping of Spring
 * Security exceptions to RFC 7807. Runs after {@link SecurityAutoConfiguration} (which owns actors
 * and authorization and has no servlet dependency) and before Spring Boot's own security
 * auto-configuration, so ours is the only filter chain and JWT decoder.
 */
@AutoConfiguration(
    after = SecurityAutoConfiguration.class,
    before = {
      org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration.class,
      OAuth2ResourceServerAutoConfiguration.class,
      ManagementWebSecurityAutoConfiguration.class
    })
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(SecurityFilterChains.class)
public class WebSecurityAutoConfiguration {
  @Bean
  @Order(WebAutoConfiguration.TRELLIS_MAPPER_ORDER + 10)
  SecurityProblemMapper securityProblemMapper(SecurityEventRecorder events, Clock clock) {
    return new SecurityProblemMapper(events, clock);
  }

  /**
   * One firewall for both chains. Parameter names are checked by default, values are not, and the
   * database refuses a NUL character. A value is checked when the application reads it.
   */
  @Bean
  HttpFirewall httpFirewall() {
    final StrictHttpFirewall firewall = new StrictHttpFirewall();
    firewall.setAllowedParameterValues(WebSecurityAutoConfiguration::isText);
    return firewall;
  }

  private static boolean isText(final String value) {
    return value
        .chars()
        .allMatch(c -> !Character.isISOControl(c) || c == '\t' || c == '\n' || c == '\r');
  }
}
