package io.trellis.platform.web.context;

import io.trellis.common.context.RequestContext;
import io.trellis.common.context.TraceContextAccessor;
import io.trellis.common.error.ForbiddenException;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.security.ActorResolver;
import io.trellis.platform.security.authz.PreviewLensResolver;
import io.trellis.platform.web.filter.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Builds the {@link RequestContext} of an HTTP request once and caches it as a request attribute.
 */
public final class RequestContextFactory {
  static final String ATTRIBUTE = RequestContextFactory.class.getName() + ".CONTEXT";

  private final ActorResolver actors;
  private final TraceContextAccessor trace;
  private final Clock clock;
  private final Supplier<PreviewLensResolver> lenses;

  /**
   * @param lenses the lens resolver, absent in an application without previews; asked only when a
   *     request names a preview
   */
  public RequestContextFactory(
      ActorResolver actors,
      TraceContextAccessor trace,
      Clock clock,
      Supplier<PreviewLensResolver> lenses) {
    this.actors = actors;
    this.trace = trace;
    this.clock = clock;
    this.lenses = lenses;
  }

  /**
   * The context already built for this request, looked up in request attributes. For edges that see
   * the attributes but not the servlet request itself (GraphQL interceptors).
   */
  public static Optional<RequestContext> cached(Map<String, Object> requestAttributes) {
    return requestAttributes.get(ATTRIBUTE) instanceof RequestContext ctx
        ? Optional.of(ctx)
        : Optional.empty();
  }

  public RequestContext from(HttpServletRequest request) {
    if (request.getAttribute(ATTRIBUTE) instanceof RequestContext cached) {
      return cached;
    }
    RequestContext ctx =
        RequestContext.builder()
            .actor(actors.currentActor())
            .correlationId(CorrelationIdFilter.correlationId(request))
            .traceId(trace.traceId().orElse(null))
            .locale(request.getLocale())
            .requestTime(clock.instant())
            .build();
    ctx = underLens(ctx, request.getHeader(HttpHeaderNames.PREVIEW_SESSION));
    request.setAttribute(ATTRIBUTE, ctx);
    return ctx;
  }

  /**
   * A request without the header is returned untouched and never reaches the resolver. One that
   * names a preview either gets its lens or fails: there is no unlensed fallback, because dropping
   * the lens would hand the caller more than the preview they asked for.
   */
  private RequestContext underLens(RequestContext ctx, String header) {
    if (header == null || header.isBlank()) {
      return ctx;
    }
    PreviewLensResolver resolver = lenses.get();
    if (resolver == null) {
      throw new ForbiddenException();
    }
    return ctx.withPreview(resolver.resolve(ctx, header.strip()));
  }
}
