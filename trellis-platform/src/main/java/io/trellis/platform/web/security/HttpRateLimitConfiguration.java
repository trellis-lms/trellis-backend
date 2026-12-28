package io.trellis.platform.web.security;

import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import io.trellis.platform.web.WebFilterOrder;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@Getter
@Accessors(fluent = true)
public class HttpRateLimitConfiguration {
  public static final String AUTH = "http.auth";
  public static final String RECOVERY = "http.recovery";
  public static final String ACTION = "http.action";
  public static final String SESSION = "http.session";

  /** Baseline quotas (TL-170 D3): every {@code /api} request, whatever the route. */
  public static final String CLIENT = "http.client";

  public static final String ACTOR = "http.actor";

  /** Charged on top of {@link #ACTOR} for a signed-in person's writes. */
  public static final String ACTOR_WRITE = "http.actor-write";

  /** Takes the place of {@link #CLIENT} on the guest routes, where many share one address. */
  public static final String GUEST = "http.guest";

  @Value("${trellis.rate-limit.http.trusted-proxies:}")
  private String trustedProxies;

  @Value("${trellis.rate-limit.http.client-quota.enabled:true}")
  private boolean clientQuotaEnabled;

  @Value("${trellis.rate-limit.http.auth:60/PT1M}")
  private String auth;

  @Value("${trellis.rate-limit.http.recovery:20/PT1M}")
  private String recovery;

  @Value("${trellis.rate-limit.http.action:60/PT1M}")
  private String action;

  @Value("${trellis.rate-limit.http.session:120/PT1M}")
  private String session;

  @Value("${trellis.rate-limit.http.client:3000/PT1M}")
  private String client;

  @Value("${trellis.rate-limit.http.guest:3000/PT1M}")
  private String guest;

  @Value("${trellis.rate-limit.http.actor:600/PT1M}")
  private String actor;

  @Value("${trellis.rate-limit.http.actor-write:300/PT1M}")
  private String actorWrite;

  /** Fails startup in production when the per-client quota cannot tell callers apart. */
  @Bean
  ClientQuotaTopologyGuard clientQuotaTopologyGuard(final Environment environment) {
    return new ClientQuotaTopologyGuard(environment, clientQuotaEnabled, trustedProxies);
  }

  @Bean
  RateLimitPolicy httpClientPolicy() {
    return policy(CLIENT, client);
  }

  @Bean
  RateLimitPolicy httpGuestPolicy() {
    return policy(GUEST, guest);
  }

  @Bean
  RateLimitPolicy httpActorPolicy() {
    return RateLimitPolicies.parse(ACTOR, "actor", value -> value, actor);
  }

  @Bean
  RateLimitPolicy httpActorWritePolicy() {
    return RateLimitPolicies.parse(ACTOR_WRITE, "actor", value -> value, actorWrite);
  }

  /**
   * Runs after authentication, inside the request-context filter, so the actor is the verified one
   * and anonymous callers (already bounded per address) are skipped.
   */
  @Bean
  FilterRegistrationBean<ActorQuotaFilter> actorQuotaFilter(
      final RateLimitEngine engine,
      final RequestContextFactory contexts,
      final ProblemResponseWriter problems) {
    final FilterRegistrationBean<ActorQuotaFilter> registration =
        new FilterRegistrationBean<>(new ActorQuotaFilter(engine, contexts, problems));
    registration.setOrder(WebFilterOrder.ACTOR_QUOTA);
    return registration;
  }

  @Bean
  RateLimitPolicy httpAuthPolicy() {
    return policy(AUTH, auth);
  }

  @Bean
  RateLimitPolicy httpRecoveryPolicy() {
    return policy(RECOVERY, recovery);
  }

  @Bean
  RateLimitPolicy httpActionPolicy() {
    return policy(ACTION, action);
  }

  @Bean
  RateLimitPolicy httpSessionPolicy() {
    return policy(SESSION, session);
  }

  @Bean
  WebMvcConfigurer clientAddressArgumentResolverConfigurer() {
    final ClientAddressArgumentResolver resolver =
        new ClientAddressArgumentResolver(new ClientAddressResolver(trustedProxies));
    return new WebMvcConfigurer() {
      @Override
      public void addArgumentResolvers(final List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(resolver);
      }
    };
  }

  private RateLimitPolicy policy(String id, String quota) {
    return RateLimitPolicies.parse(id, "ip", value -> value, quota);
  }
}
