package io.trellis.app.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.config.FeatureFlags;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.val;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A client that waits for a flag the server never sends switches a feature off without any error.
 * The published contract names every flag a browser gets, and every declared flag is decided.
 */
class FeatureFlagContractTest {
  private static final Path OPENAPI = Path.of("../contracts/openapi/openapi.json");

  /** Flags no browser is told about, each with why. A new flag goes here or in the contract. */
  private static final Map<String, String> SERVER_ONLY =
      Map.of(FeatureFlags.OPS_API, "operator endpoints, never called by a browser");

  @Test
  void theContractNamesExactlyTheFlagsThatAreNotServerOnly() throws IOException {
    // Given
    val expected = new TreeSet<>(new FeatureFlags().flagNames());
    expected.removeAll(SERVER_ONLY.keySet());

    // When
    val schemas =
        JsonMapper.builder()
            .build()
            .readTree(Files.readString(OPENAPI))
            .path("components")
            .path("schemas");
    val flags = schemas.path("ClientFeatureFlags");

    // Then
    assertEquals(expected, new TreeSet<>(flags.path("properties").propertyNames()));
    assertEquals(expected, names(flags.path("required")));
    flags
        .path("properties")
        .forEach(flag -> assertEquals("boolean", flag.path("type").asString(), flag.toString()));
    assertEquals(
        "#/components/schemas/ClientFeatureFlags",
        schemas.path("AppConfig").path("properties").path("featureFlags").path("$ref").asString());
  }

  @Test
  void everyServerOnlyEntryIsADeclaredFlag() {
    val declared = new FeatureFlags().flagNames();

    assertEquals(
        Set.of(),
        SERVER_ONLY.keySet().stream()
            .filter(flag -> !declared.contains(flag))
            .collect(Collectors.toSet()));
  }

  private static Set<String> names(final JsonNode array) {
    val names = new TreeSet<String>();
    array.forEach(name -> names.add(name.asString()));
    return names;
  }
}
