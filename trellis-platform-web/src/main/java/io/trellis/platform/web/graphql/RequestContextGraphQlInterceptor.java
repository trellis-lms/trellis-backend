package io.trellis.platform.web.graphql;

import io.trellis.common.context.AmbientRequestContext;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.WebMessages;
import io.trellis.platform.web.security.ClientAddressResolver;
import java.util.HashMap;
import java.util.Map;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import reactor.core.publisher.Mono;

/**
 * Puts the HTTP request's {@link RequestContext} (built once by the platform filter, after
 * authentication) into the GraphQL context, the way the REST argument resolver hands it to
 * controllers. Resolvers never rebuild it and never read the thread-bound copy themselves.
 */
public final class RequestContextGraphQlInterceptor implements WebGraphQlInterceptor {
  @Override
  public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
    RequestContext ctx =
        RequestContextFactory.cached(request.getAttributes())
            .or(AmbientRequestContext::current)
            .orElseThrow(
                () -> new IllegalStateException(WebMessages.GRAPHQL_REQUEST_CONTEXT_MISSING));
    final Map<String, Object> graphQlContext = new HashMap<>();
    graphQlContext.put(GraphQlContextKeys.REQUEST_CONTEXT, ctx);
    // Set by the client quota filter; the cost quota charges an anonymous caller by address.
    if (request.getAttributes().get(ClientAddressResolver.ATTRIBUTE) instanceof String address) {
      graphQlContext.put(GraphQlContextKeys.CLIENT_ADDRESS, address);
    }
    request.configureExecutionInput(
        (input, builder) -> builder.graphQLContext(graphQlContext).build());
    return chain.next(request).doOnNext(RequestContextGraphQlInterceptor::copyRetryAfter);
  }

  /** The cost quota aborts inside the engine, where only the GraphQL context can carry the wait. */
  private static void copyRetryAfter(final WebGraphQlResponse response) {
    final Long seconds =
        response
            .getExecutionInput()
            .getGraphQLContext()
            .get(GraphQlContextKeys.RETRY_AFTER_SECONDS);
    if (seconds != null) {
      response.getResponseHeaders().set(HttpHeaderNames.RETRY_AFTER, String.valueOf(seconds));
    }
  }
}
