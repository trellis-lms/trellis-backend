package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.VideoLearner;

/** Persistence port for {@link VideoLearner}. */
public interface VideoLearnerRepository {

  /** Finds the learner for {@code draft.subject()}, creating the row atomically if absent. */
  VideoLearner findOrCreate(VideoLearner draft);

  /** Overwrites time zone and daily limits; the last save wins (no version precondition). */
  void updateSettings(VideoLearner next);
}
