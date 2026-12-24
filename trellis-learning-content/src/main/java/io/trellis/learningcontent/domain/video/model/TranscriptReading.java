package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.ReadingFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.policy.WorkerRequestDue;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * The readings of one ready transcript, shared by every learner, and the state of the request that
 * computes them. Lines stay while a newer engine version recomputes them, and when that fails.
 *
 * @param id null before it is saved
 * @param failureCode set exactly when the last request failed
 * @param engineVersion the engine that made {@code lines}; null while there are none
 * @param requestedEngineVersion the current engine version when the worker was last asked
 * @param completedAt set once the worker answered the last request
 */
public record TranscriptReading(
    Long id,
    long transcriptId,
    TranscriptStatus status,
    ReadingFailureCode failureCode,
    Integer engineVersion,
    int requestedEngineVersion,
    List<ReadingLine> lines,
    Instant requestedAt,
    Instant completedAt,
    long version) {
  public static final String AGGREGATE_TYPE = "VideoTranscriptReading";
  private static final long FIRST_VERSION = 1;

  /**
   * Failures that say something about the captions, which never change once ready: only an engine
   * newer than the one asked can answer differently.
   */
  private static final Set<ReadingFailureCode> FINAL_FAILURES =
      Set.of(ReadingFailureCode.UNSUPPORTED_SCRIPT);

  public TranscriptReading {
    Checks.notNull(status, LearningContentMessages.Fields.STATUS);
    Checks.notNull(requestedAt, LearningContentMessages.Fields.REQUESTED_AT);
    if ((status == TranscriptStatus.FAILED) != (failureCode != null)) {
      throw new IllegalArgumentException(LearningContentMessages.FAILURE_CODE_MISMATCH);
    }
    lines = List.copyOf(lines);
  }

  public static TranscriptReading pending(
      final long transcriptId, final int currentEngineVersion, final Instant now) {
    return new TranscriptReading(
        null,
        transcriptId,
        TranscriptStatus.PENDING,
        null,
        null,
        currentEngineVersion,
        List.of(),
        now,
        null,
        FIRST_VERSION);
  }

  public boolean isPending() {
    return status == TranscriptStatus.PENDING;
  }

  /** A result of an engine older than the one that made the stored lines would be a step back. */
  public boolean hasNewerLinesThan(final int resultEngineVersion) {
    return engineVersion != null && engineVersion > resultEngineVersion;
  }

  /**
   * Whether asking again should reach the worker. A new engine version asks at once; a worker that
   * still answers with an older one is asked again only after the retry delay, so that each opening
   * of the video does not queue another job. A final failure is never asked of the same version
   * again, however long ago it was.
   */
  public boolean isDue(
      final int currentEngineVersion,
      final Instant now,
      final Duration retryDelay,
      final Duration pendingTimeout) {
    if (!isPending() && requestedEngineVersion < currentEngineVersion) {
      return true;
    }
    if (status == TranscriptStatus.FAILED && FINAL_FAILURES.contains(failureCode)) {
      return false;
    }
    if (status == TranscriptStatus.READY) {
      return engineVersion < currentEngineVersion && !completedAt.plus(retryDelay).isAfter(now);
    }
    return WorkerRequestDue.isDue(
        status, requestedAt, completedAt, now, retryDelay, pendingTimeout);
  }

  /**
   * A new attempt. Every transition moves the version by one; the store checks the previous one.
   */
  public TranscriptReading request(final int currentEngineVersion, final Instant now) {
    return new TranscriptReading(
        id,
        transcriptId,
        TranscriptStatus.PENDING,
        null,
        engineVersion,
        currentEngineVersion,
        lines,
        now,
        null,
        version + 1);
  }

  public TranscriptReading complete(
      final int resultEngineVersion, final List<ReadingLine> resultLines, final Instant now) {
    requirePending();
    return new TranscriptReading(
        id,
        transcriptId,
        TranscriptStatus.READY,
        null,
        resultEngineVersion,
        requestedEngineVersion,
        resultLines,
        requestedAt,
        now,
        version + 1);
  }

  public TranscriptReading fail(final ReadingFailureCode code, final Instant now) {
    requirePending();
    Checks.notNull(code, LearningContentMessages.Fields.CODE);
    return new TranscriptReading(
        id,
        transcriptId,
        TranscriptStatus.FAILED,
        code,
        engineVersion,
        requestedEngineVersion,
        lines,
        requestedAt,
        now,
        version + 1);
  }

  private void requirePending() {
    if (!isPending()) {
      throw new IllegalStateException(LearningContentMessages.READING_REQUEST_NOT_PENDING);
    }
  }
}
