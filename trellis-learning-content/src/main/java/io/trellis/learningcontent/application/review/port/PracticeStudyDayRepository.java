package io.trellis.learningcontent.application.review.port;

import java.time.LocalDate;

/** Study days earned by practising own question sets, which are recorded in another module. */
public interface PracticeStudyDayRepository {

  /** Does nothing when the learner already has the day. */
  void add(long learnerId, LocalDate studyDate);
}
