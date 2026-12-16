package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Instant;
import java.time.LocalDate;

/** Persistence port for {@link VideoLearner}. */
public interface VideoLearnerRepository {

  /** Finds the learner for {@code draft.userId()}, creating the row atomically if absent. */
  VideoLearner findOrCreate(VideoLearner draft);

  /** Overwrites time zone and daily limits; the last save wins (no version precondition). */
  void updateSettings(VideoLearner next);

  /**
   * Records study on {@code studyDate} (the learner's local day) in one guarded statement; a day
   * that is not after the last study day changes nothing. Returns whether the streak moved.
   */
  boolean recordStudyDay(Long learnerId, LocalDate studyDate, Instant now);
}
