package io.trellis.app.platform.web;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.trellis.app.error.MaintenanceModeException;
import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.common.context.ActorType;
import io.trellis.common.context.AmbientRequestContext;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.ResourceScope;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * While maintenance mode is on, answers 503 {@code MAINTENANCE_MODE} to everyone except holders of
 * {@code platform.maintenance:manage} and the requests {@link MaintenanceAccessPolicy} keeps open.
 * Runs after authentication and the request context, so the caller's permissions are known; the
 * state and the per-actor permission decision come from short-lived caches, so a normal request
 * costs no query, and an anonymous one costs no permission lookup.
 */
public final class MaintenanceModeFilter extends OncePerRequestFilter {
  /**
   * Client hint for how long to back off during a maintenance window, kept well above the 5 s state
   * cache so clients do not hammer the gate.
   */
  static final Duration RETRY_AFTER = Duration.ofSeconds(30);

  private static final long MAX_CACHED_ACTORS = 10_000;
  private static final String KEY_SEPARATOR = ":";
  private static final PermissionRequirement MANAGE =
      PermissionRequirement.anyOf(PlatformPermissions.MAINTENANCE_MANAGE);

  private final MaintenanceStateCache state;
  private final AuthorizationService authorization;
  private final ProblemResponseWriter problems;
  private final Cache<String, Boolean> decisions;

  public MaintenanceModeFilter(
      final MaintenanceStateCache state,
      final AuthorizationService authorization,
      final ProblemResponseWriter problems,
      final Duration decisionTtl) {
    this.decisions =
        Caffeine.newBuilder().maximumSize(MAX_CACHED_ACTORS).expireAfterWrite(decisionTtl).build();
    this.state = state;
    this.authorization = authorization;
    this.problems = problems;
  }

  @Override
  protected void doFilterInternal(
      final HttpServletRequest request, final HttpServletResponse response, final FilterChain chain)
      throws ServletException, IOException {
    if (!isBlocking() || MaintenanceAccessPolicy.isOpen(request) || mayManage()) {
      chain.doFilter(request, response);
      return;
    }
    problems.write(request, response, new MaintenanceModeException(RETRY_AFTER));
  }

  private boolean isBlocking() {
    // The cache absorbs a database failure itself, so the gate never fails closed.
    return state.current().enabled();
  }

  private boolean mayManage() {
    final Optional<RequestContext> ctx = AmbientRequestContext.current();
    if (ctx.isEmpty() || ctx.orElseThrow().actor().type() == ActorType.ANONYMOUS) {
      // Nobody anonymous can hold the permission, so skip the lookup entirely.
      return false;
    }
    final RequestContext known = ctx.orElseThrow();
    // Grants change rarely and a stale answer lasts one TTL, the same bound as the state itself.
    return decisions.get(
        known.actor().type().name() + KEY_SEPARATOR + known.actor().id(),
        key -> authorization.decide(known, MANAGE, ResourceScope.global()).allowed());
  }
}
