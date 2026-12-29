package io.trellis.platform.web.security;

import io.trellis.common.error.RateLimitedException;
import io.trellis.common.error.ServiceUnavailableException;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public final class HttpRateLimitFilter extends OncePerRequestFilter {
  private static final String POST = "POST";
  private static final Map<String, String> ROUTES =
      Map.ofEntries(
          Map.entry("/api/auth/login", HttpRateLimitConfiguration.AUTH),
          Map.entry("/api/auth/register", HttpRateLimitConfiguration.AUTH),
          Map.entry("/api/auth/forgot-password", HttpRateLimitConfiguration.RECOVERY),
          Map.entry("/api/auth/resend-verification", HttpRateLimitConfiguration.RECOVERY),
          Map.entry("/api/auth/reset-password", HttpRateLimitConfiguration.RECOVERY),
          Map.entry("/api/auth/verify-email", HttpRateLimitConfiguration.ACTION),
          Map.entry("/api/auth/refresh", HttpRateLimitConfiguration.SESSION),
          Map.entry("/api/auth/logout", HttpRateLimitConfiguration.SESSION),
          Map.entry("/api/auth/oauth/authorization", HttpRateLimitConfiguration.AUTH),
          Map.entry("/api/auth/oauth/sign-in", HttpRateLimitConfiguration.AUTH),
          Map.entry("/api/auth/oauth/link", HttpRateLimitConfiguration.AUTH));
  private final RateLimitEngine engine;
  private final ClientAddressResolver addresses;
  private final ProblemResponseWriter problems;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String policy = POST.equals(request.getMethod()) ? ROUTES.get(request.getServletPath()) : null;
    if (policy != null) {
      try {
        Duration wait = engine.consume(policy, addresses.resolve(request));
        if (!wait.isZero()) throw new RateLimitedException(wait);
      } catch (RateLimitedException | ServiceUnavailableException error) {
        problems.write(request, response, error);
        return;
      } catch (IllegalArgumentException error) {
        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        return;
      }
    }
    chain.doFilter(request, response);
  }
}
