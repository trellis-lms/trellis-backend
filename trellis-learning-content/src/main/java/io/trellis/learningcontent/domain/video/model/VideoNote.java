package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;

/**
 * A learner's note on one video, anchored at a point of its timeline. Immutable: an edit returns
 * the next state with {@code version + 1}, which the repository writes only if the stored version
 * is still the one that was read.
 *
 * @param learnerId {@code video_learner.id} of the owner; a note is never shown to anyone else
 */
public record VideoNote(
    Long id,
    Long learnerId,
    YoutubeVideoId videoId,
    long atMs,
    String body,
    Instant createdAt,
    Instant updatedAt,
    long version) {
  public static final String AGGREGATE_TYPE = "VideoNote";
  public static final int MAX_BODY = 2_000;

  public VideoNote {
    Checks.notNull(learnerId, LearningContentMessages.Fields.LEARNER_ID);
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notBlank(body, LearningContentMessages.Fields.BODY);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    Checks.notNull(updatedAt, LearningContentMessages.Fields.UPDATED_AT);
  }

  public static VideoNote draft(
      final Long learnerId,
      final YoutubeVideoId videoId,
      final long atMs,
      final String body,
      final Instant now) {
    return new VideoNote(null, learnerId, videoId, atMs, body, now, now, 1);
  }

  public VideoNote edit(final long nextAtMs, final String nextBody, final Instant now) {
    return new VideoNote(id, learnerId, videoId, nextAtMs, nextBody, createdAt, now, version + 1);
  }
}
