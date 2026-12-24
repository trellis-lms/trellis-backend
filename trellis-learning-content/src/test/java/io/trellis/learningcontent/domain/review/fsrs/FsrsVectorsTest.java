package io.trellis.learningcontent.domain.review.fsrs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.Rating;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import lombok.val;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Contract test: the server's FSRS port must give exactly the schedules ts-fsrs gives in the
 * browser, recorded in {@code contracts/testdata/fsrs-6.json} by the web's generator. Stability and
 * difficulty may differ in the last bits of a power, so they are compared to 1e-9.
 */
class FsrsVectorsTest {
  private static final Path VECTORS =
      Path.of(System.getProperty("trellis.contracts.dir"), "testdata", "fsrs-6.json");
  private static final double MEMORY_TOLERANCE = 1e-9;

  @Test
  void everyAnswerMatchesTsFsrs() throws IOException {
    // Given
    val root = JsonMapper.builder().build().readTree(Files.readString(VECTORS));
    val parameters = root.path("parameters");

    // Then
    assertEquals(FsrsParameters.DESIRED_RETENTION, parameters.path("desiredRetention").asDouble());
    assertEquals(FsrsParameters.MAXIMUM_INTERVAL_DAYS, parameters.path("maximumInterval").asInt());
    int answers = 0;
    for (val testCase : root.path("cases")) {
      CardSchedule card = schedule(testCase.path("start"));
      for (val step : testCase.path("steps")) {
        val label = testCase.path("name").asString() + " answer " + (answers + 1);
        card =
            FsrsScheduler.review(
                card,
                Rating.valueOf(step.path("rating").asString()),
                Instant.ofEpochMilli(step.path("at").asLong()));
        assertSame(schedule(step.path("expected")), card, label);
        answers++;
      }
    }
    assertEquals(true, answers > 1_000, "the vectors hold " + answers + " answers");
  }

  private static void assertSame(
      final CardSchedule expected, final CardSchedule actual, final String label) {
    assertEquals(expected.state(), actual.state(), label);
    assertEquals(expected.dueAt(), actual.dueAt(), label);
    assertEquals(expected.reps(), actual.reps(), label);
    assertEquals(expected.lapses(), actual.lapses(), label);
    assertEquals(expected.learningStep(), actual.learningStep(), label);
    assertEquals(expected.scheduledDays(), actual.scheduledDays(), label);
    assertEquals(expected.lastReviewedAt(), actual.lastReviewedAt(), label);
    assertEquals(expected.stability(), actual.stability(), MEMORY_TOLERANCE, label);
    assertEquals(expected.difficulty(), actual.difficulty(), MEMORY_TOLERANCE, label);
  }

  private static CardSchedule schedule(final JsonNode node) {
    val lastReviewed = node.path("lastReviewedAt");
    return new CardSchedule(
        CardState.valueOf(node.path("state").asString()),
        Instant.ofEpochMilli(node.path("dueAt").asLong()),
        node.path("stability").asDouble(),
        node.path("difficulty").asDouble(),
        node.path("reps").asInt(),
        node.path("lapses").asInt(),
        node.path("learningStep").asInt(),
        node.path("scheduledDays").asInt(),
        lastReviewed.isNull() ? null : Instant.ofEpochMilli(lastReviewed.asLong()));
  }
}
