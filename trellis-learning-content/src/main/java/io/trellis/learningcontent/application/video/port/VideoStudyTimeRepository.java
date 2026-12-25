package io.trellis.learningcontent.application.video.port;

import java.time.Instant;
import java.time.LocalDate;

/** How long a learner watched video, added up by study day. */
public interface VideoStudyTimeRepository {
  /** Adds to the day's total in one statement, so two tabs never overwrite each other. */
  void addWatched(long learnerId, LocalDate studyDate, long watchedMs, Instant now);

  /** 0 for a day without any. */
  long watchedMsOn(long learnerId, LocalDate studyDate);
}
