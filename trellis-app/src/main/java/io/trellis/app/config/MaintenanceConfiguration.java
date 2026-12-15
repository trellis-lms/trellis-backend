package io.trellis.app.config;

import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.app.platform.web.MaintenanceModeFilter;
import io.trellis.common.security.AuthorizationService;
import io.trellis.platform.web.WebFilterOrder;
import io.trellis.platform.web.error.ProblemResponseWriter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the maintenance gate into the servlet chain. */
@Configuration(proxyBeanMethods = false)
public class MaintenanceConfiguration {

  @Bean
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
  FilterRegistrationBean<MaintenanceModeFilter> maintenanceModeFilter(
      final MaintenanceStateCache state,
      final MaintenanceProperties properties,
      final AuthorizationService authorization,
      final ProblemResponseWriter problems) {
    final FilterRegistrationBean<MaintenanceModeFilter> registration =
        new FilterRegistrationBean<>(
            new MaintenanceModeFilter(state, authorization, problems, properties.cacheTtl()));
    registration.setOrder(WebFilterOrder.MAINTENANCE);
    return registration;
  }
}
