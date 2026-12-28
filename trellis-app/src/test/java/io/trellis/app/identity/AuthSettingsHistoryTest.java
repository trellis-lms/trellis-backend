package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.domain.user.UserStatus;
import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class AuthSettingsHistoryTest {
  private static final String SETTINGS = "/api/admin/settings/auth-methods";

  @LocalServerPort private int port;

  private final IdentityFixtures fixtures;
  private final RoleFixtures roles;
  private final TestApiClient http;
  private final EntityManagerFactory entityManagers;

  @Test
  void historyNamesWhoChangedTheMethodsAndNobodyForThePlatformDefault() throws Exception {
    // Given
    val token = administrator("First Administrator");

    // When
    val updated = change(token);

    // Then
    assertEquals(
        "First Administrator", updated.path("history").get(0).path("changedByName").asString());
    val history = settings(token).path("history");
    assertEquals("First Administrator", history.get(0).path("changedByName").asString());
    val initial = history.get(history.size() - 1);
    assertEquals("system", initial.path("changedBy").asString());
    assertTrue(initial.path("changedByName").isNull(), initial.toString());
  }

  @Test
  void namingPeopleCostsNoQueryPerEntry() throws Exception {
    // Given
    val token = administrator("Counting Administrator");
    change(token);
    val few = statementsFor(token);

    // When
    change(administrator("Second Administrator"));
    change(administrator("Third Administrator"));

    // Then
    assertEquals(few, statementsFor(token));
  }

  private String administrator(final String name) throws Exception {
    val userId = fixtures.nativeUser(UserStatus.ACTIVE, UUID.randomUUID() + "@example.test", name);
    roles.globalAdministrator(userId);
    return http.login(port, userId);
  }

  /** Saves the methods as they are, which is still a revision. */
  private JsonNode change(final String token) throws Exception {
    val current = settings(token);
    val body =
        Map.of(
            "password", current.path("authMethods").path("password").asBoolean(),
            "google", current.path("authMethods").path("google").asBoolean(),
            "expectedRevision", current.path("revision").asLong(),
            "reason", "Reviewed");
    return http.assertJsonBody(http.request(port, "PUT", SETTINGS, token, body), 200);
  }

  private JsonNode settings(final String token) throws Exception {
    return http.assertJsonBody(http.request(port, "GET", SETTINGS, token, null), 200);
  }

  private long statementsFor(final String token) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        settings(token);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }
}
