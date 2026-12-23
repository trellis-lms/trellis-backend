package io.trellis.classroom.infrastructure.security;

import io.trellis.classroom.api.security.ClassroomRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ClassroomRateLimitConfiguration {

  @Value("${trellis.rate-limit.policies.classroom-write:60/PT1M}")
  private String write;

  @Value("${trellis.rate-limit.policies.classroom-invite-accept:10/PT1M,30/PT1H}")
  private String inviteAccept;

  @Bean
  RateLimitPolicy classroomWritePolicy() {
    return RateLimitPolicies.parse(
        ClassroomRateLimitPolicies.WRITE, "actor", value -> value, write);
  }

  @Bean
  RateLimitPolicy classroomInviteAcceptPolicy() {
    return RateLimitPolicies.parse(
        ClassroomRateLimitPolicies.INVITE_ACCEPT, "actor", value -> value, inviteAccept);
  }
}
