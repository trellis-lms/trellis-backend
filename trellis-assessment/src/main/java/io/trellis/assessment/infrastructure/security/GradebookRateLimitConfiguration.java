package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GradebookRateLimitConfiguration {

  @Value("${trellis.rate-limit.policies.assessment-gradebook-export:10/PT1M}")
  private String export;

  @Bean
  RateLimitPolicy assessmentGradebookExportPolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.GRADEBOOK_EXPORT, "actor", value -> value, export);
  }
}
