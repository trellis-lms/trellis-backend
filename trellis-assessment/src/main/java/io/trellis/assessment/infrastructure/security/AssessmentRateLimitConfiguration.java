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

  @Value("${trellis.rate-limit.policies.assessment-round-write:60/PT1M}")
  private String roundWrite;

  @Value("${trellis.rate-limit.policies.assessment-round-reminder:10/PT1M}")
  private String roundReminder;

  @Value("${trellis.rate-limit.policies.assessment-attempt-write:120/PT1M}")
  private String attemptWrite;

  @Bean
  RateLimitPolicy assessmentAttemptWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.ATTEMPT_WRITE, "actor", value -> value, attemptWrite);
  }

  @Bean
  RateLimitPolicy assessmentRoundReminderPolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.ROUND_REMINDER, "actor", value -> value, roundReminder);
  }

  @Bean
  RateLimitPolicy assessmentRoundWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.ROUND_WRITE, "actor", value -> value, roundWrite);
  }

  @Bean
  RateLimitPolicy assessmentWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.WRITE, "actor", value -> value, write);
  }
}
