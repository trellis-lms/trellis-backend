package io.trellis.notification.infrastructure.security;

import io.trellis.notification.api.security.NotificationRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class NotificationRateLimitConfiguration {
  @Value("${trellis.rate-limit.policies.notification-create:30/PT1M}")
  private String create;

  @Value("${trellis.rate-limit.policies.notification-inbox-read:120/PT1M}")
  private String inboxRead;

  @Value("${trellis.rate-limit.policies.notification-inbox-stream:30/PT1M}")
  private String inboxStream;

  @Bean
  RateLimitPolicy notificationCreatePolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        NotificationRateLimitPolicies.CREATE, "actor", value -> value, create);
  }

  @Bean
  RateLimitPolicy notificationInboxReadPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        NotificationRateLimitPolicies.INBOX_READ, "actor", value -> value, inboxRead);
  }

  @Bean
  RateLimitPolicy notificationInboxStreamPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        NotificationRateLimitPolicies.INBOX_STREAM, "actor", value -> value, inboxStream);
  }
}
