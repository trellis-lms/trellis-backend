package io.trellis.platform.security;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.config.ConfigKeys;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import io.trellis.platform.security.audit.persistence.JpaSecurityEventStore;
import io.trellis.platform.security.audit.persistence.SecurityEventRepository;
import io.trellis.platform.security.authz.AudiencePermissionResolver;
import io.trellis.platform.security.authz.DefaultAuthorizationService;
import io.trellis.platform.security.authz.PermissionCatalogScanner;
import io.trellis.platform.security.authz.PermissionResolver;
import io.trellis.platform.security.jwt.JwtActorMapper;
import io.trellis.platform.security.jwt.SecurityContextActorResolver;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.actuate.endpoint.SanitizingFunction;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Profiles;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Security wiring that every deployable needs: actor resolution, the permission catalogue and the
 * deny-by-default {@code AuthorizationService}. It has no servlet dependency on purpose, so a
 * consumer or upgrade job authorises use cases exactly like the API server does; the HTTP edge
 * (filter chain, JWT decoder bean, problem mapping) lives in {@code WebSecurityAutoConfiguration},
 * which runs after this one.
 */
@AutoConfiguration
@Import({SecurityProperties.class, SecurityEventRepository.class, JpaSecurityEventStore.class})
public class SecurityAutoConfiguration {
  /** Profiles allowed to start without an issuer; every token is then rejected. */
  public static final Profiles LENIENT_PROFILES = Profiles.of("dev | test");

  /**
   * Packages scanned for {@code @PermissionCatalog}; the init script renames it with the project.
   */
  static final List<String> CATALOG_PACKAGES = List.of("io.trellis");

  @Bean
  @ConditionalOnMissingBean
  PermissionRegistry permissionRegistry() {
    return PermissionCatalogScanner.scan(
        CATALOG_PACKAGES, SecurityAutoConfiguration.class.getClassLoader());
  }

  @Bean
  SecurityEventRecorder securityEventRecorder(
      SecurityEventRepository events,
      PlatformTransactionManager manager,
      Clock clock,
      MeterRegistry meters) {
    return new SecurityEventRecorder(events, manager, clock, meters);
  }

  @Bean
  JwtActorMapper jwtActorMapper(
      SecurityProperties properties,
      PermissionRegistry permissionRegistry,
      ObjectProvider<ExternalPrincipalResolver> principalResolver) {
    return new JwtActorMapper(properties, permissionRegistry, principalResolver::getIfAvailable);
  }

  @Bean
  ActorResolver securityContextActorResolver() {
    return new SecurityContextActorResolver();
  }

  @Bean
  @ConditionalOnMissingBean
  AuthorizationService authorizationService(
      PermissionResolver resolver,
      ObjectProvider<AudiencePermissionResolver> audiences,
      MeterRegistry meters) {
    // No audience source means no audience holds anything: a lens then denies instead of allowing.
    return new DefaultAuthorizationService(
        resolver, audiences.getIfAvailable(() -> audience -> Set.of()), meters);
  }

  /** Redacts sensitive and unclassified product keys in actuator env/configprops output. */
  @Bean
  SanitizingFunction productPropertiesSanitizer() {
    return data ->
        ConfigKeys.isProductKey(data.getKey()) && SensitiveProperties.isSensitive(data.getKey())
            ? data.withSanitizedValue()
            : data;
  }
}
