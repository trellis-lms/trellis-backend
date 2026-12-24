package io.trellis.learningcontent.domain.video.policy;

import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;

/**
 * Turns a score or a self-rating into an outcome. The thresholds are the web player's ({@code
 * EXERCISE_OUTCOME}), and changeset 013 backfilled old rows with the same numbers: a change here
 * changes what "missed" means for answers already stored.
 */
public final class PracticeOutcomes {
  public static final int DICTATION_SHAKY_FROM = 60;
  public static final int DICTATION_FINE_FROM = 90;

  /** A fill-in is fine only when every blank is right, and missed only when none is. */
  public static final int FILL_BLANK_SHAKY_FROM = 1;

  public static final int FILL_BLANK_FINE_FROM = 100;

  private PracticeOutcomes() {}

  /**
   * @param selfRating required for a self-rated kind, ignored otherwise
   */
  public static PracticeOutcome of(
      final PracticeExerciseKind kind, final int score, final SelfRating selfRating) {
    return switch (kind) {
      case SHADOWING, LISTEN_REPEAT -> ofRating(selfRating);
      case DICTATION -> ofScore(score, DICTATION_SHAKY_FROM, DICTATION_FINE_FROM);
      case FILL_BLANK -> ofScore(score, FILL_BLANK_SHAKY_FROM, FILL_BLANK_FINE_FROM);
    };
  }

  private static PracticeOutcome ofRating(final SelfRating rating) {
    return switch (rating) {
      case GOOD -> PracticeOutcome.FINE;
      case OK -> PracticeOutcome.SHAKY;
      case HARD -> PracticeOutcome.MISSED;
    };
  }

  private static PracticeOutcome ofScore(final int score, final int shakyFrom, final int fineFrom) {
    if (score >= fineFrom) {
      return PracticeOutcome.FINE;
    }
    return score >= shakyFrom ? PracticeOutcome.SHAKY : PracticeOutcome.MISSED;
  }
}
