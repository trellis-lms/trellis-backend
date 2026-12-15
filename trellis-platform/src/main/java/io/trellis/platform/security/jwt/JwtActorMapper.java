package io.trellis.platform.security.jwt;

import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.platform.error.PlatformMessages;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import io.trellis.platform.security.ExternalPrincipalResolver;
import io.trellis.platform.security.SecurityProperties;
import io.trellis.platform.security.authz.DeclaredPermissions;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;

/**
 * Turns a validated JWT into an {@link Actor} without losing the provenance of its claims.
 *
 * <p>JWTs come from the configured OpenID Connect (OIDC) provider. The bundled local stack uses
 * Keycloak.
 *
 * <p>Roles and permissions stay apart on purpose. A role is only a name: it grants nothing until
 * {@code role_permission} maps it. A permission arriving in the token is honoured, but only when a
 * {@code @PermissionCatalog} declares it - otherwise an identity provider could invent authority
 * simply by naming a claim value well.
 *
 * <p>Every principal is linked to a {@code users} row through the {@link ExternalPrincipalResolver}
 * before the actor is built, so a disabled account is rejected and no token is accepted without a
 * row. The actor id is the decimal id of that row (ADR 0013).
 */
@RequiredArgsConstructor
public final class JwtActorMapper {
  /** The roles and permissions claims are addressed by a dotted path, split with this regex. */
  private static final String CLAIM_PATH_SEPARATOR = "\\.";

  private final SecurityProperties properties;
  private final PermissionRegistry permissionRegistry;

  /** Looked up per token because the implementing module registers its bean independently. */
  private final Supplier<ExternalPrincipalResolver> principalResolver;

  public Actor toActor(final Jwt token) {
    final String issuer = token.getClaimAsString(JwtClaimNames.ISS);
    if (issuer == null || issuer.isBlank()) {
      throw new BadCredentialsException(PlatformMessages.IDENTITY_CLAIMS_INVALID);
    }

    final Set<String> roles = stringsAtPath(token.getClaims(), properties.rolesClaim());
    final Set<Permission> permissions =
        DeclaredPermissions.parse(
            stringsAtPath(token.getClaims(), properties.permissionsClaim()),
            permissionRegistry,
            DeclaredPermissions.SOURCE_TOKEN);

    final String clientId = token.getClaimAsString(properties.serviceClaim());
    if (clientId != null && !clientId.isBlank()) {
      final Long serviceId =
          linkToUser(
              new ExternalPrincipal(
                  ExternalPrincipalKind.SERVICE, issuer, clientId, clientId, null));
      return Actor.service(serviceId.toString(), roles, permissions);
    }

    if (token.getSubject() == null || token.getSubject().isBlank()) {
      throw new BadCredentialsException(PlatformMessages.IDENTITY_CLAIMS_INVALID);
    }

    final Long userId =
        linkToUser(
            new ExternalPrincipal(
                ExternalPrincipalKind.USER,
                issuer,
                token.getSubject(),
                displayNameOf(token),
                token.getClaimAsString(StandardClaimNames.EMAIL)));

    return Actor.user(userId.toString(), roles, permissions, IdentityOrigin.OIDC);
  }

  private Long linkToUser(final ExternalPrincipal principal) {
    final ExternalPrincipalResolver resolver = principalResolver.get();
    if (resolver == null) {
      throw new BadCredentialsException(PlatformMessages.IDENTITY_PRINCIPAL_RESOLVER_MISSING);
    }
    return resolver.resolve(principal);
  }

  private static String displayNameOf(final Jwt token) {
    final String name = token.getClaimAsString(StandardClaimNames.NAME);
    if (name != null && !name.isBlank()) {
      return name;
    }
    return token.getClaimAsString(StandardClaimNames.PREFERRED_USERNAME);
  }

  /**
   * Reads the string collection at a dotted claim path; anything else at that path reads as absent.
   */
  private static Set<String> stringsAtPath(
      final Map<String, Object> claims, final String dottedPath) {
    Object node = claims;
    for (final String segment : dottedPath.split(CLAIM_PATH_SEPARATOR)) {
      if (!(node instanceof Map<?, ?> map)) {
        return Set.of();
      }
      node = map.get(segment);
    }
    final Set<String> values = new HashSet<>();
    if (node instanceof Collection<?> items) {
      items.forEach(item -> values.add(String.valueOf(item)));
    }
    return values;
  }
}
