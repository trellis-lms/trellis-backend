package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.anyList;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.common.context.Actor;
import io.trellis.common.context.TraceContextAccessor;
import io.trellis.platform.aspect.ratelimit.LocalRateLimiterStore;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import io.trellis.platform.aspect.ratelimit.RateLimiterStore;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.ProblemFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import io.trellis.platform.web.error.TrellisProblemMapper;
import io.trellis.platform.web.path.LoggablePath;
import io.trellis.platform.web.security.ActorQuotaFilter;
import io.trellis.platform.web.security.ClientAddressResolver;
import io.trellis.platform.web.security.ClientQuotaFilter;
import io.trellis.platform.web.security.HttpRateLimitConfiguration;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** TL-170 D3: the per-address and per-actor baseline quotas, on the real engine and local store. */
class BaselineQuotaTest {
  private static final String QUOTA_FREE = "100/PT1H";
  private static final String COURSES = "/api/courses";
  private static final String PROXIES = "10.0.0.0/8";
  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final ProblemResponseWriter problems =
      new ProblemResponseWriter(
          new ProblemFactory(
              List.of(new TrellisProblemMapper()),
              TraceContextAccessor.NOOP,
              new LoggablePath(List::of)),
          JsonMapper.builder().build());
  private final AtomicReference<Actor> caller = new AtomicReference<>(Actor.anonymous());

  @Test
  void clientQuotaExceededAnswers429WithRetryAfter() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine("2/PT1H", QUOTA_FREE), new ClientAddressResolver(""), problems);

    // When
    val first = call(client, address("192.0.2.1"));
    val second = call(client, address("192.0.2.1"));
    val third = call(client, address("192.0.2.1"));

    // Then
    assertEquals(200, first.getStatus());
    assertEquals(200, second.getStatus());
    assertEquals(429, third.getStatus());
    assertNotNull(third.getHeader("Retry-After"));
    assertTrue(Long.parseLong(third.getHeader("Retry-After")) >= 1);
  }

  @Test
  void internalKeyCallersAreNotChargedTheAddressBaseline() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine("1/PT1H", QUOTA_FREE), new ClientAddressResolver(""), problems);
    call(client, address("192.0.2.1"));
    val worker = address("192.0.2.1");
    worker.setAttribute(ClientQuotaFilter.INTERNAL_CALLER_ATTRIBUTE, Boolean.TRUE);

    // When
    val sameAddressOverQuota = call(client, address("192.0.2.1"));
    val verifiedWorker = call(client, worker);
    val verifiedWorkerAgain = call(client, worker);

    // Then
    assertEquals(429, sameAddressOverQuota.getStatus());
    assertEquals(200, verifiedWorker.getStatus());
    assertEquals(200, verifiedWorkerAgain.getStatus());
  }

  @Test
  void unparseableClientAddressIsAProblemResponse() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine(QUOTA_FREE, QUOTA_FREE), new ClientAddressResolver(""), problems);

    // When
    val response = call(client, address("not-an-address"));

    // Then
    assertEquals(400, response.getStatus());
    assertTrue(response.getContentAsString().contains("INVALID_CLIENT_ADDRESS"));
  }

  @Test
  void clientsGetDistinctBuckets() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine("1/PT1H", QUOTA_FREE), new ClientAddressResolver(""), problems);
    call(client, address("192.0.2.1"));

    // When
    val sameClient = call(client, address("192.0.2.1"));
    val otherClient = call(client, address("192.0.2.2"));

    // Then
    assertEquals(429, sameClient.getStatus());
    assertEquals(200, otherClient.getStatus());
  }

  @Test
  void anonymousAndAuthenticatedCallersAreChargedToDistinctBuckets() throws Exception {
    // Given
    val engine = engine(QUOTA_FREE, "2/PT1H");
    val actors = new ActorQuotaFilter(engine, contexts(), problems);
    val alice = Actor.user("alice", Set.of(), Set.of());
    val bob = Actor.user("bob", Set.of(), Set.of());

    // When
    caller.set(alice);
    call(actors, address("192.0.2.1"));
    call(actors, address("192.0.2.1"));
    val aliceOver = call(actors, address("192.0.2.1"));
    caller.set(Actor.anonymous());
    val anonymous = call(actors, address("192.0.2.1"));
    caller.set(bob);
    val otherActor = call(actors, address("192.0.2.1"));

    // Then
    assertEquals(429, aliceOver.getStatus());
    assertNotNull(aliceOver.getHeader("Retry-After"));
    assertEquals(200, anonymous.getStatus());
    assertEquals(200, otherActor.getStatus());
  }

  @Test
  void anUntrustedPeerCannotBuyANewBucketWithASpoofedForwardedAddress() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine("1/PT1H", QUOTA_FREE), new ClientAddressResolver(PROXIES), problems);
    call(client, forwarded("192.0.2.1", "198.51.100.1"));

    // When
    val rotated = call(client, forwarded("192.0.2.1", "198.51.100.2"));

    // Then
    assertEquals(429, rotated.getStatus());
  }

  @Test
  void clientsBehindTheTrustedProxyGetDistinctBuckets() throws Exception {
    // Given
    val client =
        new ClientQuotaFilter(
            engine("1/PT1H", QUOTA_FREE), new ClientAddressResolver(PROXIES), problems);
    call(client, forwarded("10.0.0.5", "198.51.100.1"));

    // When
    val sameClient = call(client, forwarded("10.0.0.5", "198.51.100.1"));
    val otherClient = call(client, forwarded("10.0.0.5", "198.51.100.2"));

    // Then
    assertEquals(429, sameClient.getStatus());
    assertEquals(200, otherClient.getStatus());
  }

  @Test
  void aPersonsWritesSpendASmallerBucketThanTheirReads() throws Exception {
    // Given
    val actors = new ActorQuotaFilter(engine(QUOTA_FREE, "10/PT1H"), contexts(), problems);
    caller.set(Actor.user("alice", Set.of(), Set.of()));
    call(actors, write());

    // When
    val secondWrite = call(actors, write());
    val read = call(actors, address("192.0.2.1"));

    // Then
    assertEquals(429, secondWrite.getStatus());
    assertNotNull(secondWrite.getHeader("Retry-After"));
    assertEquals(200, read.getStatus());
  }

  @Test
  void aServicesWritesAreNotChargedToTheWriteBucket() throws Exception {
    // Given
    val actors = new ActorQuotaFilter(engine(QUOTA_FREE, "10/PT1H"), contexts(), problems);
    caller.set(Actor.service("worker", Set.of(), Set.of()));
    call(actors, write());

    // When
    val secondWrite = call(actors, write());

    // Then
    assertEquals(200, secondWrite.getStatus());
  }

  @Test
  void baselineQuotasAllowRequestsWhenTheStoreIsDown() throws Exception {
    // Given
    val store = mock(RateLimiterStore.class);
    when(store.tryConsume(anyString(), anyList()))
        .thenThrow(new IllegalStateException("redis down"));
    when(store.tryConsume(anyString(), anyList(), anyLong()))
        .thenThrow(new IllegalStateException("redis down"));
    val client = new ClientQuotaFilter(engine(store), new ClientAddressResolver(""), problems);

    // When
    val response = call(client, address("192.0.2.1"));

    // Then
    assertEquals(200, response.getStatus());
    assertEquals(
        1.0,
        meters
            .counter(
                "trellis.rate.limit",
                "policy",
                HttpRateLimitConfiguration.CLIENT,
                "layer",
                "http",
                "outcome",
                "fail_open",
                "store",
                "memory")
            .count());
  }

  private RateLimitEngine engine(final String client, final String actor) {
    return engine(new LocalRateLimiterStore(1000), client, actor);
  }

  private RateLimitEngine engine(final RateLimiterStore store) {
    return engine(store, QUOTA_FREE, QUOTA_FREE);
  }

  private RateLimitEngine engine(
      final RateLimiterStore store, final String client, final String actor) {
    val policies =
        List.<RateLimitPolicy>of(
            RateLimitPolicies.parse(
                HttpRateLimitConfiguration.CLIENT, "ip", value -> value, client),
            RateLimitPolicies.parse(
                HttpRateLimitConfiguration.ACTOR, "actor", value -> value, actor),
            RateLimitPolicies.parse(
                HttpRateLimitConfiguration.ACTOR_WRITE, "actor", value -> value, "1/PT1H"));
    return new RateLimitEngine(
        store, policies, RateLimitEngineTest.properties(), meters, Clock.systemUTC());
  }

  private RequestContextFactory contexts() {
    return new RequestContextFactory(
        caller::get, TraceContextAccessor.NOOP, Clock.systemUTC(), () -> null);
  }

  private MockHttpServletResponse call(
      final org.springframework.web.filter.OncePerRequestFilter filter,
      final MockHttpServletRequest request)
      throws Exception {
    val response = new MockHttpServletResponse();
    filter.doFilter(
        request, response, (FilterChain) (req, res) -> ((HttpServletResponse) res).setStatus(200));
    return response;
  }

  private static MockHttpServletRequest write() {
    val request = address("192.0.2.1");
    request.setMethod("POST");
    return request;
  }

  private static MockHttpServletRequest forwarded(final String peer, final String client) {
    val request = address(peer);
    request.addHeader("X-Forwarded-For", client);
    return request;
  }

  private static MockHttpServletRequest address(final String remote) {
    val request = new MockHttpServletRequest("GET", COURSES);
    request.setServletPath(COURSES);
    request.setRemoteAddr(remote);
    return request;
  }
}
