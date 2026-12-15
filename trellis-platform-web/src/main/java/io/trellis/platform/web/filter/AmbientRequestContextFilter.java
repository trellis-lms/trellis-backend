package io.trellis.platform.web.filter;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.AmbientRequestContext;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.logging.LogKeys;
import io.trellis.common.preview.PreviewGuards;
import io.trellis.common.preview.PreviewLens;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs after authentication: binds the request's {@link RequestContext} for edge code (aspects,
 * executors) and puts the actor into the MDC so every log line says who acted.
 */
public final class AmbientRequestContextFilter extends OncePerRequestFilter {
  static final String PREVIEW_METRIC = "trellis.preview.lens.requests";
  static final String PREVIEW_AUDIENCE_TAG = "audience";
  static final String PREVIEW_CACHE_CONTROL = "private, no-store";

  private final RequestContextFactory factory;
  private final ProblemResponseWriter problems;
  private final MeterRegistry meters;

  public AmbientRequestContextFilter(
      RequestContextFactory factory, ProblemResponseWriter problems, MeterRegistry meters) {
    this.factory = factory;
    this.problems = problems;
    this.meters = meters;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    RequestContext ctx;
    try {
      ctx = factory.from(request);
    } catch (TrellisException refused) {
      // A filter runs before Spring MVC, so no @ControllerAdvice will map this.
      problems.write(request, response, refused);
      return;
    }
    if (ctx.preview().isPresent()) {
      PreviewLens lens = ctx.preview().orElseThrow();
      meters.counter(PREVIEW_METRIC, PREVIEW_AUDIENCE_TAG, lens.audience().name()).increment();
      // Previewed content is the caller's private view of unpublished work: no shared cache keeps
      // it.
      response.setHeader(HttpHeaders.CACHE_CONTROL, PREVIEW_CACHE_CONTROL);
      if (!PreviewReadOnlyPolicy.permits(request)) {
        problems.write(request, response, PreviewGuards.readOnly());
        return;
      }
    }
    MDC.put(LogKeys.ACTOR, ctx.actor().id());
    MDC.put(LogKeys.ACTOR_TYPE, ctx.actor().type().name());
    try (AmbientRequestContext.Scope scope = AmbientRequestContext.open(ctx)) {
      chain.doFilter(request, response);
    } finally {
      MDC.remove(LogKeys.ACTOR);
      MDC.remove(LogKeys.ACTOR_TYPE);
    }
  }
}
