package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A key sentence is done in a step once played, self-rated or dictated, whatever the score; a step
 * is done when every key sentence is; the lesson is done when every assigned step is.
 */
public final class LessonProgress {
  private LessonProgress() {}

  public static boolean isComplete(
      final Collection<LessonStep> steps,
      final List<Integer> keyCueIndexes,
      final List<SentenceProgress> sentences) {
    final Map<Integer, SentenceProgress> byCue =
        sentences.stream()
            .collect(Collectors.toMap(SentenceProgress::cueIndex, Function.identity()));
    return steps.stream()
        .allMatch(step -> keyCueIndexes.stream().allMatch(index -> isDone(step, byCue.get(index))));
  }

  private static boolean isDone(final LessonStep step, final SentenceProgress sentence) {
    if (sentence == null) {
      return false;
    }
    return switch (step) {
      case WATCH -> sentence.watchedAt() != null;
      case SHADOW -> sentence.shadowTries() > 0;
      case DICTATION -> sentence.dictationTries() > 0;
    };
  }
}
