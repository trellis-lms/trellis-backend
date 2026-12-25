package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.api.live.LiveProtocol;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The one public path of live challenges: the upgrade request, which carries no bearer token and is
 * authenticated by its ticket. A chain of its own, ahead of the API's, because that one judges the
 * origin by the REST CORS list and expects a token.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class LiveSocketSecurityConfiguration {
  private static final String WEBSOCKET = "websocket";

  @Bean
  @Order(Ordered.HIGHEST_PRECEDENCE + 15)
  SecurityFilterChain liveSocketSecurityFilterChain(final HttpSecurity http) throws Exception {
    return http.securityMatcher(
            request ->
                HttpMethod.GET.matches(request.getMethod())
                    && request
                        .getRequestURI()
                        .startsWith(request.getContextPath() + LiveProtocol.PATH)
                    && WEBSOCKET.equalsIgnoreCase(request.getHeader(HttpHeaders.UPGRADE)))
        .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
        .csrf(csrf -> csrf.disable())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .build();
  }
}
