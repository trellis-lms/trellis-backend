package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

/** A token that no longer opens a session counts as none where no session is needed. */
@SecurityTestContext
@RequiredArgsConstructor
class DeadSessionOnPublicEndpointTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final IdentityApi identityApi;
  private final MutableClock clock;

  @Test
  void publicReadsAnswerAsWithoutASessionAndProtectedOnesStillRefuse() throws Exception {
    // Given: a malformed, a revoked and an expired token.
    clock.freeze();
    val revoked = identities.session(UserStatus.ACTIVE);
    identities.revoke(revoked);
    val expired = identities.session(UserStatus.ACTIVE);
    clock.advance(Duration.ofDays(1));
    val dead = List.of("not-a-token", revoked.access().raw(), expired.access().raw());

    for (val token : dead) {
      // When, then
      for (val path :
          List.of("/api/app-config", "/api/platform/maintenance", "/api/platform/seo")) {
        assertStatus(HttpStatus.OK, get(path, token));
      }
      assertStatus(HttpStatus.NOT_FOUND, get("/api/guest/exam-links/ZZZZZZ", token));
      assertStatus(HttpStatus.UNAUTHORIZED, identityApi.profile(port, token));
    }
  }

  private HttpResponse<String> get(final String path, final String token) throws Exception {
    return http.request(port, "GET", path, token, null);
  }

  private static void assertStatus(final HttpStatus expected, final HttpResponse<String> response) {
    assertEquals(expected.value(), response.statusCode(), response.uri() + " " + response.body());
  }
}
