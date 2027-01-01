package io.trellis.identity;

import io.trellis.common.id.ReferenceCodeGenerator;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.ServiceOnlyPermissions;
import io.trellis.identity.application.port.GrantResourceLookup;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.support.CapabilityScopeParser;
import io.trellis.identity.application.support.GrantTargetValidator;
import io.trellis.identity.application.support.MultiSessionPolicy;
import io.trellis.identity.application.support.PreviewScopes;
import io.trellis.identity.application.support.ResourceRoleRegistry;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SingleSessionPolicy;
import io.trellis.identity.application.usecase.feedback.SendFeedbackCommand;
import io.trellis.identity.application.usecase.settings.UpdateAuthMethodSettingsCommand;
import io.trellis.identity.infrastructure.persistence.authorization.PermissionRepository;
import io.trellis.identity.infrastructure.persistence.authorization.RolePermissionRepository;
import io.trellis.identity.infrastructure.security.BcryptPasswordHasher;
import io.trellis.identity.infrastructure.security.PermissionCatalogVerifier;
import io.trellis.identity.infrastructure.security.RolePermissionVerifier;
import io.trellis.identity.infrastructure.security.SecureTokenCodec;
import io.trellis.identity.infrastructure.security.StoredPermissionResolver;
import io.trellis.platform.audit.SecurityOnlyAuditActions;
import io.trellis.platform.security.authz.PermissionResolver;
import io.trellis.platform.security.authz.ResourceRoleRelationship;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Registers the native identity lifecycle; Keycloak JWT authentication remains available in
 * parallel.
 */
@AutoConfiguration
@Import({
  IdentityProperties.class,
  GoogleSignInProperties.class,
  IdentityMailProperties.class,
  MailServerProperties.class,
  PasswordHashProperties.class,
  SingleSessionProperties.class,
  SessionPurgeProperties.class,
  PreviewProperties.class,
  PreviewPurgeProperties.class
})
@ComponentScan(
    basePackages = {
      "io.trellis.identity.application",
      "io.trellis.identity.infrastructure",
      "io.trellis.identity.web"
    })
public class IdentityModule {
  public static final String NAME = "identity";
  private static final int MAX_DEFAULT_CONCURRENT_HASHES = 8;

  /** A session renews itself every few minutes; only the security trail lists that. */
  @Bean
  SecurityOnlyAuditActions identitySecurityOnlyAuditActions() {
    return () -> Set.of(IdentityAuditActions.REFRESH);
  }

  @Bean
  SecureRandom identitySecureRandom() {
    return new SecureRandom();
  }

  @Bean
  TokenCodec secureTokenCodec(SecureRandom random) {
    return new SecureTokenCodec(random);
  }

  @Bean
  ReferenceCodeGenerator passwordResetCodeGenerator(SecureRandom random) {
    return new ReferenceCodeGenerator("PW", random);
  }

  @Bean
  PasswordHasher passwordHasher(
      final IdentityProperties properties, final PasswordHashProperties hashing) {
    final int maxConcurrent =
        hashing.maxConcurrent() > 0 ? hashing.maxConcurrent() : defaultMaxConcurrentHashes();

    return new BcryptPasswordHasher(
        new BCryptPasswordEncoder(properties.bcryptStrength()),
        properties.bcryptStrength(),
        maxConcurrent,
        hashing.waitTimeout(),
        hashing.retryAfter());
  }

  /**
   * One processor is left for everything that is not hashing. The ceiling keeps a many-core host
   * that is shared with other services from giving sign-ins nearly all of it.
   */
  private static int defaultMaxConcurrentHashes() {
    final int spareProcessors = Runtime.getRuntime().availableProcessors() - 1;
    return Math.max(1, Math.min(spareProcessors, MAX_DEFAULT_CONCURRENT_HASHES));
  }

  @Bean
  ValidationPipeline<UpdateAuthMethodSettingsCommand> updateAuthMethodSettingsValidationPipeline(
      final List<CommandValidator<UpdateAuthMethodSettingsCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SendFeedbackCommand> sendFeedbackValidationPipeline(
      final List<CommandValidator<SendFeedbackCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  BreakGlassAccounts breakGlassAccounts(final IdentityProperties properties) {
    return new BreakGlassAccounts(properties.breakGlassEmails());
  }

  /** The flag is read once here; retiring it later deletes one policy class and this branch. */
  @Bean
  SessionConcurrencyPolicy sessionConcurrencyPolicy(
      final SingleSessionProperties singleSession,
      final UserRepository userRepository,
      final UserSessionRepository userSessionRepository,
      final PreviewSessionRepository previewSessionRepository) {
    if (!singleSession.enabled()) {
      return new MultiSessionPolicy();
    }
    return new SingleSessionPolicy(
        userRepository,
        userSessionRepository,
        previewSessionRepository,
        singleSession.refreshGrace());
  }

  /** Only scopes whose owning module registers a preview permission can be previewed. */
  @Bean
  PreviewScopes previewScopes(final List<GrantResourceLookup> resourceLookups) {
    return new PreviewScopes(
        resourceLookups.stream()
            .filter(lookup -> lookup.previewPermission().isPresent())
            .collect(
                Collectors.toUnmodifiableMap(GrantResourceLookup::scopeType, Function.identity())));
  }

  @Bean
  RolePermissionVerifier rolePermissionVerifier(
      RolePermissionRepository mappings, PermissionRegistry permissions) {
    return new RolePermissionVerifier(mappings, permissions);
  }

  @Bean
  PermissionCatalogVerifier permissionCatalogVerifier(
      final PermissionRepository permissionTable, final PermissionRegistry permissions) {
    return new PermissionCatalogVerifier(permissionTable, permissions);
  }

  @Bean
  @ConditionalOnMissingBean(PermissionResolver.class)
  PermissionResolver permissionResolver(
      RoleGrantStore grants,
      UserRepository users,
      List<ServiceOnlyPermissions> serviceOnly,
      Clock clock) {
    return new StoredPermissionResolver(grants, users, codesOf(serviceOnly), clock);
  }

  @Bean
  ResourceRoleRegistry resourceRoleRegistry(
      final ObjectProvider<ResourceRoleRelationship> declarations) {
    // Optional: an app without a resource-owning module simply registers no lifecycle roles.
    return new ResourceRoleRegistry(declarations.orderedStream().toList());
  }

  @Bean
  CapabilityScopeParser capabilityScopeParser(final List<GrantResourceLookup> resourceLookups) {
    return new CapabilityScopeParser(
        resourceLookups.stream()
            .map(GrantResourceLookup::scopeType)
            .collect(Collectors.toUnmodifiableSet()));
  }

  /** Validates new grants; each resource scope is registered by the module that owns it. */
  @Bean
  GrantTargetValidator grantTargetValidator(
      final UserRepository userRepository,
      final List<GrantResourceLookup> resourceLookups,
      final RoleGrantStore roleGrantStore,
      final List<ServiceOnlyPermissions> serviceOnly) {
    final Map<String, GrantResourceLookup> lookupsByScope =
        resourceLookups.stream()
            .collect(
                Collectors.toUnmodifiableMap(GrantResourceLookup::scopeType, Function.identity()));

    return new GrantTargetValidator(
        userRepository, lookupsByScope, roleGrantStore, codesOf(serviceOnly));
  }

  private static Set<String> codesOf(final List<ServiceOnlyPermissions> serviceOnly) {
    return serviceOnly.stream()
        .flatMap(permissions -> permissions.codes().stream())
        .collect(Collectors.toUnmodifiableSet());
  }
}
