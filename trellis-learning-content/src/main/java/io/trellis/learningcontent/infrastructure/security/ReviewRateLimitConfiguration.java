package io.trellis.learningcontent.infrastructure.security;

import io.trellis.learningcontent.api.security.ReviewRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ReviewRateLimitConfiguration {
  private static final String SUBJECT_ACTOR = "actor";

  @Value("${trellis.rate-limit.policies.review-answer:120/PT1M}")
  private String answer;

  @Value("${trellis.rate-limit.policies.review-write:60/PT1M}")
  private String write;

  @Bean
  RateLimitPolicy reviewAnswerPolicy() {
    return RateLimitPolicies.parse(
        ReviewRateLimitPolicies.ANSWER, SUBJECT_ACTOR, value -> value, answer);
  }

  @Bean
  RateLimitPolicy reviewWritePolicy() {
    return RateLimitPolicies.parse(
        ReviewRateLimitPolicies.WRITE, SUBJECT_ACTOR, value -> value, write);
  }
}
