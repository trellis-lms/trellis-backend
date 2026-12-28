package io.trellis.assessment.web.live;

import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.livechallenge.port.LiveTicketStore;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeProperties;
import io.trellis.assessment.application.livechallenge.usecase.connecting.ConsumeLiveTicketUseCase;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.aspect.feature.FeatureFlagSource;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.web.error.TrellisProblemMapper;
import io.trellis.platform.web.security.ClientAddressResolver;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.server.HandshakeInterceptor;

/**
 * Lets a connection through on a listed origin and an unused ticket. The ticket travels as the
 * second subprotocol, never in the URL, where proxies log it; nothing here logs or echoes it.
 */
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class LiveHandshakeInterceptor implements HandshakeInterceptor {
  static final String CHALLENGE_ID = "live.challengeId";
  static final String PERSON_ID = "live.personId";
  static final String ROLE = "live.role";
  private static final String COMPONENT = "live-challenge-handshake";

  private final ConsumeLiveTicketUseCase consumeTicket;
  private final LiveChallengeProperties properties;
  private final RateLimitEngine rateLimits;
  private final ClientAddressResolver addresses;
  private final Clock clock;
  private final FeatureFlagSource flags;

  LiveHandshakeInterceptor(
      final ConsumeLiveTicketUseCase consumeTicket,
      final LiveChallengeProperties properties,
      final RateLimitEngine rateLimits,
      @Value("${trellis.rate-limit.http.trusted-proxies:}") final String trustedProxies,
      final Clock clock,
      final FeatureFlagSource flags) {
    this.flags = flags;
    this.consumeTicket = consumeTicket;
    this.properties = properties;
    this.rateLimits = rateLimits;
    this.addresses = new ClientAddressResolver(trustedProxies);
    this.clock = clock;
  }

  @Override
  public boolean beforeHandshake(
      final ServerHttpRequest request,
      final ServerHttpResponse response,
      final WebSocketHandler handler,
      final Map<String, Object> attributes) {
    if (!flags.isEnabled(AssessmentFeatureFlags.EXAMS)) {
      return refuse(response, HttpStatus.NOT_FOUND);
    }
    final String origin = request.getHeaders().getOrigin();
    if (origin == null || !properties.allowedOrigins().contains(origin)) {
      return refuse(response, HttpStatus.FORBIDDEN);
    }
    final Duration wait =
        rateLimits.consumeFailOpen(AssessmentRateLimitPolicies.LIVE_HANDSHAKE, addressOf(request));
    if (!wait.isZero()) {
      response
          .getHeaders()
          .set(HttpHeaderNames.RETRY_AFTER, TrellisProblemMapper.retryAfterSeconds(wait));
      return refuse(response, HttpStatus.TOO_MANY_REQUESTS);
    }

    final List<String> offered = protocolsOf(request.getHeaders());
    final String path = request.getURI().getPath();
    final Optional<Long> challengeId = Caller.parseId(path.substring(path.lastIndexOf('/') + 1));
    if (offered.size() != 2
        || !LiveProtocol.SUBPROTOCOL.equals(offered.getFirst())
        || challengeId.isEmpty()) {
      return refuse(response, HttpStatus.UNAUTHORIZED);
    }
    final Optional<LiveTicketStore.Holder> holder =
        consumeTicket.execute(
            RequestContext.system(COMPONENT, clock), challengeId.get(), offered.get(1));
    if (holder.isEmpty()) {
      return refuse(response, HttpStatus.UNAUTHORIZED);
    }
    attributes.put(CHALLENGE_ID, challengeId.get());
    attributes.put(PERSON_ID, holder.get().personId());
    attributes.put(ROLE, holder.get().role());
    return true;
  }

  @Override
  public void afterHandshake(
      final ServerHttpRequest request,
      final ServerHttpResponse response,
      final WebSocketHandler handler,
      final Exception failure) {
    // Nothing is held between the handshake and the connection.
  }

  private String addressOf(final ServerHttpRequest request) {
    return addresses.resolve(((ServletServerHttpRequest) request).getServletRequest());
  }

  private static List<String> protocolsOf(final HttpHeaders headers) {
    return headers.getOrEmpty(WebSocketHttpHeaders.SEC_WEBSOCKET_PROTOCOL).stream()
        .flatMap(value -> Arrays.stream(value.split(",")))
        .map(String::strip)
        .filter(value -> !value.isEmpty())
        .toList();
  }

  private static boolean refuse(final ServerHttpResponse response, final HttpStatus status) {
    response.setStatusCode(status);
    return false;
  }
}
