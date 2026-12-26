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

  @Value("${trellis.rate-limit.policies.assessment-share:20/PT1M,100/PT1H}")
  private String share;

  @Value("${trellis.rate-limit.policies.assessment-round-write:60/PT1M}")
  private String roundWrite;

  @Value("${trellis.rate-limit.policies.assessment-round-reminder:10/PT1M}")
  private String roundReminder;

  @Value("${trellis.rate-limit.policies.assessment-attempt-write:120/PT1M}")
  private String attemptWrite;

  @Value("${trellis.rate-limit.policies.assessment-live-write:30/PT1M}")
  private String liveWrite;

  @Value("${trellis.rate-limit.policies.assessment-live-ticket:30/PT1M}")
  private String liveTicket;

  @Value("${trellis.rate-limit.policies.assessment-live-read:120/PT1M}")
  private String liveRead;

  @Value("${trellis.rate-limit.policies.assessment-live-handshake:1200/PT1M}")
  private String liveHandshake;

  @Value("${trellis.rate-limit.policies.assessment-link-lookup:120/PT1M,1200/PT1H}")
  private String linkLookup;

  @Value("${trellis.rate-limit.policies.assessment-guest-create:60/PT1M,600/PT1H}")
  private String guestCreate;

  @Value("${trellis.rate-limit.policies.assessment-guest-write:120/PT1M}")
  private String guestWrite;

  @Bean
  RateLimitPolicy assessmentLinkLookupPolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.LINK_LOOKUP, "address", value -> value, linkLookup);
  }

  @Bean
  RateLimitPolicy assessmentGuestCreatePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.GUEST_CREATE, "address", value -> value, guestCreate);
  }

  @Bean
  RateLimitPolicy assessmentGuestWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.GUEST_WRITE, "guest", value -> value, guestWrite);
  }

  @Bean
  RateLimitPolicy assessmentLiveWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.LIVE_WRITE, "actor", value -> value, liveWrite);
  }

  @Bean
  RateLimitPolicy assessmentLiveTicketPolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.LIVE_TICKET, "actor", value -> value, liveTicket);
  }

  @Bean
  RateLimitPolicy assessmentLiveReadPolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.LIVE_READ, "actor", value -> value, liveRead);
  }

  @Bean
  RateLimitPolicy assessmentLiveHandshakePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.LIVE_HANDSHAKE, "address", value -> value, liveHandshake);
  }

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
  RateLimitPolicy assessmentSharePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.SHARE, "actor", value -> value, share);
  }

  @Bean
  RateLimitPolicy assessmentWritePolicy() {
    return RateLimitPolicies.parse(
        AssessmentRateLimitPolicies.WRITE, "actor", value -> value, write);
  }
}
