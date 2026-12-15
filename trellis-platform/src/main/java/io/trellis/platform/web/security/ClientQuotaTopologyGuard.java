package io.trellis.platform.web.security;

import io.trellis.platform.web.error.WebMessages;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;

/**
 * Refuses to start in production with the per-client quota on and no trusted proxy declared. Behind
 * the web proxy every request then resolves to the proxy's own address, so one caller could spend
 * the whole site's bucket. An operator must either declare the proxy ranges or switch the quota off
 * on purpose.
 */
public final class ClientQuotaTopologyGuard implements InitializingBean {
  private static final String PRODUCTION_PROFILE = "prod";

  private final Environment environment;
  private final boolean clientQuotaEnabled;
  private final String trustedProxies;

  public ClientQuotaTopologyGuard(
      final Environment environment,
      final boolean clientQuotaEnabled,
      final String trustedProxies) {
    this.environment = environment;
    this.clientQuotaEnabled = clientQuotaEnabled;
    this.trustedProxies = trustedProxies;
  }

  @Override
  public void afterPropertiesSet() {
    if (environment.matchesProfiles(PRODUCTION_PROFILE)
        && clientQuotaEnabled
        && trustedProxies.isBlank()) {
      throw new IllegalStateException(WebMessages.CLIENT_QUOTA_REQUIRES_TRUSTED_PROXIES);
    }
  }
}
