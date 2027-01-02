package io.trellis.learningcontent.domain.review.policy;

import io.trellis.learningcontent.domain.review.model.Rating;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;

/**
 * A sentence card whose exercise the server graded leaves the learner only the ratings its outcome
 * allows: a missed sentence is not rated as known.
 */
public final class SentenceRatings {
  private SentenceRatings() {}

  public static boolean allows(final PracticeOutcome outcome, final Rating rating) {
    return switch (outcome) {
      case MISSED -> rating == Rating.AGAIN;
      case SHAKY -> rating == Rating.HARD;
      case FINE -> rating == Rating.GOOD || rating == Rating.EASY;
    };
  }
}
