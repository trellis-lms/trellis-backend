package io.trellis.platform.web;

import org.springframework.core.Ordered;

/**
 * Servlet filter order of the platform. Spring's {@code ServerHttpObservationFilter} runs at {@code
 * HIGHEST_PRECEDENCE + 1} and opens the server span, so correlation runs after it to see the trace
 * id. Spring Security's chain runs at -100, so the request-context filter, which needs the
 * authenticated actor, runs after.
 */
public final class WebFilterOrder {
  public static final int CORRELATION_ID = Ordered.HIGHEST_PRECEDENCE + 10;
  public static final int REQUEST_LOG = Ordered.HIGHEST_PRECEDENCE + 20;

  /** After the request log so a shed request is logged with its 503, before any real work. */
  public static final int CONCURRENCY_LIMIT = Ordered.HIGHEST_PRECEDENCE + 25;

  public static final int REQUEST_BODY_LIMIT = Ordered.HIGHEST_PRECEDENCE + 30;
  public static final int REQUEST_CONTEXT = -90;

  /** Right after the request context, so the per-actor quota sees the authenticated actor. */
  public static final int ACTOR_QUOTA = REQUEST_CONTEXT + 1;

  /**
   * After the actor quota, so the gate sees the authenticated actor and a quota-shed request never
   * reads the maintenance state.
   */
  public static final int MAINTENANCE = ACTOR_QUOTA + 1;

  private WebFilterOrder() {}
}
