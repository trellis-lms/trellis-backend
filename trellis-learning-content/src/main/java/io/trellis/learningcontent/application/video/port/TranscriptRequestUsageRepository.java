package io.trellis.learningcontent.application.video.port;

import java.time.LocalDate;

public interface TranscriptRequestUsageRepository {
  /**
   * Counts one more new transcript for the person on that day, only while it stays within the
   * policy's daily number. Concurrent counts of one person queue on the row.
   *
   * @return false when nothing was added
   */
  boolean charge(long userId, LocalDate day);
}
