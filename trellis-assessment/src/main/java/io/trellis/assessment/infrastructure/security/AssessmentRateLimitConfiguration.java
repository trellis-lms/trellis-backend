package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AssessmentRateLimitConfiguration {

  @Value("${trellis.rate-limit.policies.assessment-write:60/PT1M}")
  private String write;

  @Bean
  RateLimitPolicy assessmentWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.WRITE, "actor", value -> value, write);
  }
}
