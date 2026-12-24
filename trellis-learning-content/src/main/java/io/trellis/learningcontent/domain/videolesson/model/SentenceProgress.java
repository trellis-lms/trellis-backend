package io.trellis.learningcontent.domain.videolesson.model;

import io.trellis.learningcontent.api.dto.SelfRating;
import java.time.Instant;

/**
 * One student's figures for one key sentence. Neither audio nor the typed text is here. Immutable:
 * each try returns the next figures.
 *
 * @param selfRating the latest, null before the first try at saying it
 * @param dictationBest the best score, null before the first try at writing it
 */
public record SentenceProgress(
    Long assignmentId,
    Long studentId,
    int cueIndex,
    Instant watchedAt,
    SelfRating selfRating,
    int shadowTries,
    Integer dictationBest,
    int dictationTries,
    Instant updatedAt) {

  public static SentenceProgress none(
      final Long assignmentId, final Long studentId, final int cueIndex, final Instant now) {
    return new SentenceProgress(assignmentId, studentId, cueIndex, null, null, 0, null, 0, now);
  }

  /** Playing it again changes nothing. */
  public SentenceProgress watched(final Instant now) {
    return watchedAt != null
        ? this
        : new SentenceProgress(
            assignmentId,
            studentId,
            cueIndex,
            now,
            selfRating,
            shadowTries,
            dictationBest,
            dictationTries,
            now);
  }

  public SentenceProgress shadowed(final SelfRating rating, final Instant now) {
    return new SentenceProgress(
        assignmentId,
        studentId,
        cueIndex,
        watchedAt,
        rating,
        shadowTries + 1,
        dictationBest,
        dictationTries,
        now);
  }

  public SentenceProgress dictated(final int score, final Instant now) {
    return new SentenceProgress(
        assignmentId,
        studentId,
        cueIndex,
        watchedAt,
        selfRating,
        shadowTries,
        dictationBest == null ? score : Math.max(dictationBest, score),
        dictationTries + 1,
        now);
  }
}
