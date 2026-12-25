package io.trellis.learningcontent.application.review.mapper;

import io.trellis.learningcontent.application.review.view.ReviewSettingsView;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.video.model.VideoLearner;

/** Hand-written mapping of a learner's review settings. */
public final class ReviewSettingsMapper {
  private ReviewSettingsMapper() {}

  public static ReviewSettingsView toView(final VideoLearner learner) {
    return new ReviewSettingsView(
        learner.sentenceCardsAutomatic(),
        learner.sentenceCardsPerDay(),
        ReviewLimits.NEW_PER_DAY,
        ReviewLimits.REVIEWS_PER_DAY,
        learner.dailyGoalMinutes(),
        learner.version());
  }
}
