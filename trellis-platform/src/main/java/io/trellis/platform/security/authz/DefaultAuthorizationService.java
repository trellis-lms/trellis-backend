package io.trellis.platform.security.authz;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.preview.PreviewLens;
import io.trellis.common.security.AuthorizationDecision;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Deny by default. The system actor is allowed in a branch subclasses cannot change (the class is
 * final), so no customisation can forget the bypass or open it by accident. Emits {@code
 * trellis.authz.decisions{outcome, actor_type}}.
 */
public final class DefaultAuthorizationService implements AuthorizationService {
  private static final Logger log = LoggerFactory.getLogger(DefaultAuthorizationService.class);
  private static final String METRIC = "trellis.authz.decisions";

  private final PermissionResolver permissions;
  private final AudiencePermissionResolver audiences;
  private final MeterRegistry meters;

  /**
   * Without an audience source a preview lens holds nothing, so every request under one is denied.
   */
  public DefaultAuthorizationService(PermissionResolver permissions, MeterRegistry meters) {
    this(permissions, audience -> Set.of(), meters);
  }

  public DefaultAuthorizationService(
      PermissionResolver permissions, AudiencePermissionResolver audiences, MeterRegistry meters) {
    this.permissions = permissions;
    this.audiences = audiences;
    this.meters = meters;
  }

  @Override
  public AuthorizationDecision decide(
      RequestContext ctx, PermissionRequirement requirement, ResourceScope scope) {
    AuthorizationDecision decision =
        switch (ctx.actor()) {
          case Actor.SystemActor system -> AuthorizationDecision.allow("system actor");
          case Actor.AnonymousActor anonymous -> AuthorizationDecision.deny("anonymous actor");
          case Actor.UserActor user -> byPermissions(ctx, user, requirement, scope);
          case Actor.ServiceActor service -> byPermissions(ctx, service, requirement, scope);
        };
    meters
        .counter(
            METRIC,
            "outcome",
            decision.allowed() ? "allow" : "deny",
            "actor_type",
            ctx.actor().type().name(),
            "scope_type",
            scope.type())
        .increment();
    if (!decision.allowed()) {
      log.atInfo()
          .addKeyValue("requirement", requirement)
          .addKeyValue("scopeType", scope.type())
          .addKeyValue("reason", decision.reason())
          .log("Authorization denied");
    }
    return decision;
  }

  private AuthorizationDecision byPermissions(
      RequestContext ctx, Actor actor, PermissionRequirement requirement, ResourceScope scope) {
    Optional<PreviewLens> lens = ctx.preview();
    if (lens.isEmpty()) {
      return requirement.isSatisfiedBy(permissions.permissionsOf(actor, scope))
          ? AuthorizationDecision.allow("permission granted")
          : AuthorizationDecision.deny("missing permission");
    }
    return underLens(lens.get(), actor, requirement, scope);
  }

  /**
   * A lens narrows, never widens: only the previewed scope is reachable, and there the caller keeps
   * what both they and the audience hold. The global scope is a different scope, so list endpoints
   * and every other resource read as not visible.
   */
  private AuthorizationDecision underLens(
      PreviewLens lens, Actor actor, PermissionRequirement requirement, ResourceScope scope) {
    if (!lens.scope().equals(scope)) {
      return AuthorizationDecision.deny("outside preview scope");
    }
    Set<Permission> allowed = new HashSet<>(permissions.permissionsOf(actor, scope));
    allowed.retainAll(audiences.permissionsOf(lens.audience()));
    return requirement.isSatisfiedBy(allowed)
        ? AuthorizationDecision.allow("permission granted under preview")
        : AuthorizationDecision.deny("missing permission under preview");
  }
}
