package io.trellis.learningcontent.domain.videolesson.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Instant;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

class LessonProgressTest {
  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final List<Integer> KEYS = List.of(0, 2);

  @Test
  void aStepIsDoneOnlyWhenEveryKeySentenceIsWhateverTheScore() {
    // Given
    val steps = List.of(LessonStep.DICTATION);

    // When
    val one = List.of(at(0).dictated(0, NOW));
    val both = List.of(at(0).dictated(0, NOW), at(2).dictated(10, NOW));

    // Then
    assertFalse(LessonProgress.isComplete(steps, KEYS, one));
    assertTrue(LessonProgress.isComplete(steps, KEYS, both));
  }

  @Test
  void everyAssignedStepIsNeeded() {
    // Given
    val steps = List.of(LessonStep.WATCH, LessonStep.SHADOW);
    val watched = List.of(at(0).watched(NOW), at(2).watched(NOW));
    val alsoSaid =
        watched.stream().map(sentence -> sentence.shadowed(SelfRating.HARD, NOW)).toList();

    // Then
    assertFalse(LessonProgress.isComplete(steps, KEYS, watched));
    assertTrue(LessonProgress.isComplete(steps, KEYS, alsoSaid));
  }

  @Test
  void dictationKeepsTheBestScoreAndShadowingTheLatestRating() {
    // When
    val sentence =
        at(0)
            .dictated(80, NOW)
            .dictated(40, NOW)
            .shadowed(SelfRating.HARD, NOW)
            .shadowed(SelfRating.GOOD, NOW);

    // Then
    assertEquals(80, sentence.dictationBest());
    assertEquals(2, sentence.dictationTries());
    assertEquals(SelfRating.GOOD, sentence.selfRating());
    assertEquals(2, sentence.shadowTries());
  }

  private static SentenceProgress at(final int cueIndex) {
    return SentenceProgress.none(1L, 2L, cueIndex, NOW);
  }
}
