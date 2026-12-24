package io.trellis.learningcontent.domain.review.policy;

import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.util.List;

/**
 * When practice makes a sentence card by itself: the newest answer of the sentence was missed, or
 * the two newest were both shaky. The web mock's {@code needsSentenceCard}.
 */
public final class SentenceCardRule {
  private static final int SHAKY_IN_A_ROW = 2;

  /** How many of the newest answers the rule reads. */
  public static final int ANSWERS_READ = SHAKY_IN_A_ROW;

  private SentenceCardRule() {}

  /**
   * @param newestFirst outcomes of the learner's answers to one sentence of one video, newest first
   */
  public static boolean needsCard(final List<PracticeOutcome> newestFirst) {
    if (newestFirst.isEmpty()) {
      return false;
    }
    if (newestFirst.getFirst() == PracticeOutcome.MISSED) {
      return true;
    }
    return newestFirst.size() >= SHAKY_IN_A_ROW
        && newestFirst.subList(0, SHAKY_IN_A_ROW).stream()
            .allMatch(outcome -> outcome == PracticeOutcome.SHAKY);
  }
}
