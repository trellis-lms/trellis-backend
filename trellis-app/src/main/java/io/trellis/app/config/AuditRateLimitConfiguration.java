package io.trellis.app.config;

import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuditRateLimitConfiguration {
  public static final String EXPORT_POLICY = "platform-audit-export";
  private static final String SUBJECT_TYPE = "actor";

  @Value("${trellis.rate-limit.policies.platform-audit-export:3/PT1M}")
  private String export;

  @Bean
  RateLimitPolicy auditExportPolicy() {
    return RateLimitPolicies.parse(EXPORT_POLICY, SUBJECT_TYPE, value -> value, export);
  }
}
