package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import java.util.Optional;

/** Port to {@code video_transcript_reading}. Runs inside the caller's transaction. */
public interface TranscriptReadingRepository {
  Optional<TranscriptReading> find(long transcriptId);

  /**
   * Saves the request unless the transcript already has one; the unique key decides, so concurrent
   * asks start one job.
   *
   * @return the saved row, or empty when one already existed
   */
  Optional<TranscriptReading> createIfAbsent(TranscriptReading reading);

  /**
   * Writes {@code next} when the row still has its version; the stored version then moves on. Lines
   * are written only for a {@code READY} row, so a new or failed attempt keeps the stored ones.
   */
  boolean updateIfVersionMatches(TranscriptReading next);
}
