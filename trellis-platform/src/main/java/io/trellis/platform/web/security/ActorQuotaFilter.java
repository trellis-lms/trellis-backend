package io.trellis.platform.web.security;

import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.RateLimitedException;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Baseline quota per authenticated actor (TL-170 D3). It is a servlet filter ordered right after
 * the platform's request-context filter, which runs after Spring Security: by then the bearer, the
 * internal-key delegation and any preview lens are resolved, so the bucket belongs to the verified
 * caller and a forged token never spends someone else's quota. Anonymous and system callers are
 * skipped; anonymous ones are bounded per address by {@link ClientQuotaFilter}. A person's writes
 * also spend a smaller bucket; services do not, because a worker reporting a backlog of results is
 * legitimate load. Fails open.
 */
@RequiredArgsConstructor
public final class ActorQuotaFilter extends OncePerRequestFilter {
  private static final String API_PREFIX = "/api/";
  private static final String KEY_SEPARATOR = ":";
  private static final Set<String> READ_METHODS =
      Set.of(HttpMethod.GET.name(), HttpMethod.HEAD.name());
  private final RateLimitEngine engine;
  private final RequestContextFactory contexts;
  private final ProblemResponseWriter problems;

  @Override
  protected boolean shouldNotFilter(final HttpServletRequest request) {
    return !request.getRequestURI().startsWith(API_PREFIX)
        || HttpMethod.OPTIONS.matches(request.getMethod());
  }

  @Override
  protected void doFilterInternal(
      final HttpServletRequest request, final HttpServletResponse response, final FilterChain chain)
      throws ServletException, IOException {
    final RequestContext ctx = contexts.from(request);
    final String subject = subjectOf(ctx.actor());
    if (subject != null) {
      Duration wait = engine.consumeFailOpen(HttpRateLimitConfiguration.ACTOR, subject);
      if (wait.isZero() && isPersonsWrite(ctx.actor(), request.getMethod())) {
        wait = engine.consumeFailOpen(HttpRateLimitConfiguration.ACTOR_WRITE, subject);
      }
      if (!wait.isZero()) {
        problems.write(request, response, new RateLimitedException(wait));
        return;
      }
    }
    chain.doFilter(request, response);
  }

  private static boolean isPersonsWrite(final Actor actor, final String method) {
    return actor instanceof Actor.UserActor && !READ_METHODS.contains(method);
  }

  /** The bucket subject of an actor, or null when the actor is not charged individually. */
  public static String subjectOf(final Actor actor) {
    return switch (actor) {
      case Actor.UserActor user -> actor.type().name() + KEY_SEPARATOR + user.id();
      case Actor.ServiceActor service -> actor.type().name() + KEY_SEPARATOR + service.id();
      case Actor.SystemActor system -> null;
      case Actor.AnonymousActor anonymous -> null;
    };
  }
}
