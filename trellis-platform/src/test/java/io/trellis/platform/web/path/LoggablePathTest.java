package io.trellis.platform.web.path;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoggablePathTest {
  private final LoggablePath paths =
      new LoggablePath(
          () ->
              List.of(
                  "/api/links/{code}",
                  "/api/links/{code}/attempts/{attemptId}",
                  "/api/banks/{id}",
                  "/api/banks/mine",
                  "/api/shared/{id}",
                  "/api/shared/{token}/open"));

  @ParameterizedTest
  @CsvSource({
    // Known route: record ids stay, the secret does not, all digits or not.
    "/api/links/K7Q4MP/attempts/12, /api/links/:code/attempts/12",
    "/api/links/234567, /api/links/:code",
    "/api/links/K7Q-4MP, /api/links/:code",
    "/api/banks/42, /api/banks/42",
    "/api/banks/mine, /api/banks/mine",
    "/api/banks/K7Q4MP, /api/banks/:id",
    // Unknown route, or an altered one: nothing after the last known segment.
    "/api/links/K7Q4MP/attempt/12, /api/links/:code/***/***",
    "/api/link/K7Q4MP, /api/***/***",
    "/api/banks/42;token=K7Q4MP, /api/banks/:id",
    "//api//links/K7Q4MP/, //api//links/:code/",
    "/K7Q4MP, /***",
    // One position, two meanings: digits show only when every route means a record id.
    "/api/shared/234567, /api/shared/:id",
  })
  void showsOnlyWhatTheRouteTableVouchesFor(final String path, final String shown) {
    assertEquals(shown, paths.of(path));
  }
}
