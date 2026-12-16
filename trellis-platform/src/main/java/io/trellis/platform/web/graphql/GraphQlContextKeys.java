package io.trellis.platform.web.graphql;

/** Keys of values the platform puts into the GraphQL context. */
public final class GraphQlContextKeys {
  /**
   * The operation's {@code io.trellis.common.context.RequestContext}. Controllers take it as
   * {@code @ContextValue(GraphQlContextKeys.REQUEST_CONTEXT) RequestContext ctx} and pass it to the
   * application service.
   */
  public static final String REQUEST_CONTEXT = "trellisRequestContext";

  /**
   * The caller's resolved address (a String), put there for anonymous callers, who have no actor to
   * charge GraphQL cost to. Absent when no quota filter ran.
   */
  public static final String CLIENT_ADDRESS = "trellisClientAddress";

  /** Seconds a client must wait, set when the cost quota refused the operation. */
  public static final String RETRY_AFTER_SECONDS = "trellisRetryAfterSeconds";

  private GraphQlContextKeys() {}
}
