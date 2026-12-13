package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.VideoLearnerView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;

public final class VideoLearnerMapper {
  private VideoLearnerMapper() {}

  public static VideoLearnerView toVideoLearnerView(final VideoLearner learner) {
    return new VideoLearnerView(
        String.valueOf(learner.id()),
        learner.timeZone(),
        learner.dailyNewLimit(),
        learner.dailyReviewLimit());
  }
}
