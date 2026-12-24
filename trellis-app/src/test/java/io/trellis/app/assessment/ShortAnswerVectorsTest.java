package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.trellis.assessment.domain.grading.policy.ShortAnswerText;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.val;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Java must normalize a short answer as {@code contracts/testdata/short-answer.json} says. */
class ShortAnswerVectorsTest {
  private static final Path VECTORS =
      Path.of(System.getProperty("trellis.contracts.dir"), "testdata", "short-answer.json");

  @Test
  void normalizingMatchesSharedVectors() throws IOException {
    val cases = JsonMapper.shared().readTree(Files.readString(VECTORS)).path("cases");

    assertFalse(cases.isEmpty());
    for (val vector : cases) {
      assertEquals(
          vector.path("expected").asString(),
          ShortAnswerText.normalize(vector.path("input").asString()),
          vector.path("name").asString());
    }
  }
}
