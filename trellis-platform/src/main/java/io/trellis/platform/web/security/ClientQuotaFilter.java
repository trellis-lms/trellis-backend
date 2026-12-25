package io.trellis.platform.web.security;

import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.RateLimitedException;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.web.error.ProblemResponseWriter;
import io.trellis.platform.web.error.WebMessages;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Baseline quota per client address for every {@code /api} request (TL-170 D3), whatever its route
 * and whether or not it is authenticated. It fails open when the limiter store is down: the
 * route-specific policies of {@link HttpRateLimitFilter} still fail closed where abuse is costly.
 * The guest routes have a wider quota of their own, because a whole class behind one address takes
 * an exam on them without any account to be counted by.
 */
@RequiredArgsConstructor
public final class ClientQuotaFilter extends OncePerRequestFilter {
  /**
   * Request attribute set by the internal-key filter once the key and the delegated principal are
   * verified. Such callers are not charged to an address bucket: workers share a pod address and
   * the web proxy shares its own, so charging them would throttle everyone together. The per-actor
   * quota still bounds them.
   */
  public static final String INTERNAL_CALLER_ATTRIBUTE =
      ClientQuotaFilter.class.getName() + ".INTERNAL_CALLER";

  private static final String API_PREFIX = "/api/";
  private static final String GUEST_PREFIX = "/api/guest/";
  private final RateLimitEngine engine;
  private final ClientAddressResolver addresses;
  private final ProblemResponseWriter problems;

  @Override
  protected boolean shouldNotFilter(final HttpServletRequest request) {
    // A CORS preflight carries no credentials and no work; counting it would double a browser's
    // cost.
    return !request.getServletPath().startsWith(API_PREFIX)
        || HttpMethod.OPTIONS.matches(request.getMethod())
        || request.getAttribute(INTERNAL_CALLER_ATTRIBUTE) != null;
  }

  @Override
  protected void doFilterInternal(
      final HttpServletRequest request, final HttpServletResponse response, final FilterChain chain)
      throws ServletException, IOException {
    final String address;
    try {
      address = addresses.resolve(request);
    } catch (IllegalArgumentException invalid) {
      problems.write(
          request,
          response,
          new TrellisException(
              PlatformErrorCode.INVALID_CLIENT_ADDRESS,
              WebMessages.CLIENT_ADDRESS_INVALID,
              invalid));
      return;
    }
    request.setAttribute(ClientAddressResolver.ATTRIBUTE, address);
    final Duration wait =
        engine.consumeFailOpen(
            request.getServletPath().startsWith(GUEST_PREFIX)
                ? HttpRateLimitConfiguration.GUEST
                : HttpRateLimitConfiguration.CLIENT,
            address);
    if (!wait.isZero()) {
      problems.write(request, response, new RateLimitedException(wait));
      return;
    }
    chain.doFilter(request, response);
  }
}
