package io.trellis.identity.infrastructure.security;

import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class IdentityRateLimitConfiguration {
  @Value("${trellis.rate-limit.policies.identity-login:5/PT1M}")
  private String login;

  @Bean
  RateLimitPolicy identityLoginPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.LOGIN,
        "email",
        value -> io.trellis.identity.domain.user.EmailAddress.of(value).value(),
        login);
  }

  @Value("${trellis.rate-limit.policies.identity-register:3/PT15M}")
  private String register;

  @Bean
  RateLimitPolicy identityRegisterPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.REGISTER,
        "email",
        value -> io.trellis.identity.domain.user.EmailAddress.of(value).value(),
        register);
  }

  @Value("${trellis.rate-limit.policies.identity-account-mail:1/PT1M,3/PT1H}")
  private String accountMail;

  @Bean
  RateLimitPolicy identityAccountMailPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.ACCOUNT_MAIL,
        "email",
        value -> io.trellis.identity.domain.user.EmailAddress.of(value).value(),
        accountMail);
  }

  @Value("${trellis.rate-limit.policies.identity-preview-start:20/PT1M}")
  private String previewStart;

  @Bean
  RateLimitPolicy identityPreviewStartPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.PREVIEW_START, "actor", value -> value, previewStart);
  }

  @Value("${trellis.rate-limit.policies.identity-user-admin:30/PT1M}")
  private String userAdmin;

  @Bean
  RateLimitPolicy identityUserAdminPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.USER_ADMIN, "actor", value -> value, userAdmin);
  }

  @Value("${trellis.rate-limit.policies.identity-guide-write:30/PT1M}")
  private String guideWrite;

  @Bean
  RateLimitPolicy identityGuideWritePolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.GUIDE_WRITE, "actor", value -> value, guideWrite);
  }

  @Value("${trellis.rate-limit.policies.identity-teaching-start:10/PT1M}")
  private String teachingStart;

  @Bean
  RateLimitPolicy identityTeachingStartPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.TEACHING_START, "actor", value -> value, teachingStart);
  }

  @Value("${trellis.rate-limit.policies.identity-feedback-send:10/PT1H}")
  private String feedbackSend;

  @Bean
  RateLimitPolicy identityFeedbackSendPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.FEEDBACK_SEND, "actor", value -> value, feedbackSend);
  }

  @Value("${trellis.rate-limit.policies.identity-mail-test:5/PT1M}")
  private String mailTest;

  @Bean
  RateLimitPolicy identityMailTestPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.MAIL_TEST, "actor", value -> value, mailTest);
  }

  @Value("${trellis.rate-limit.policies.identity-reset:5/PT15M}")
  private String reset;

  @Bean
  RateLimitPolicy identityResetPolicy() {
    return io.trellis.platform.aspect.ratelimit.RateLimitPolicies.parse(
        IdentityRateLimitPolicies.RESET,
        "email",
        value -> io.trellis.identity.domain.user.EmailAddress.of(value).value(),
        reset);
  }
}
