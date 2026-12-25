package io.trellis.learningcontent.domain.videolesson.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Instant;

/**
 * A teacher's video lesson without its content: the unsaved edits and every saved revision are read
 * apart, because they are large. Title to word count describe the last save, or the draft while the
 * lesson was never saved. Immutable: each change returns the next state at {@code version + 1}.
 *
 * @param ownerId {@code users.id} of the teacher
 * @param latestRevision 0 while never saved
 * @param draftSavedAt null when there are no unsaved edits
 */
public record VideoLesson(
    Long id,
    Long ownerId,
    String videoId,
    String title,
    String channelName,
    String language,
    int durationSeconds,
    int keySentenceCount,
    int wordCount,
    int latestRevision,
    Instant draftSavedAt,
    boolean embedRefused,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "VideoLesson";

  public VideoLesson {
    Checks.notNull(ownerId, LearningContentMessages.Fields.OWNER_ID);
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    Checks.notNull(updatedAt, LearningContentMessages.Fields.UPDATED_AT);
  }

  /** A lesson that exists only as a draft. */
  public static VideoLesson create(
      final Long ownerId, final LessonContent draft, final Instant now) {
    return new VideoLesson(
        null,
        ownerId,
        draft.videoId(),
        draft.title(),
        draft.channelName(),
        draft.language(),
        draft.durationSeconds(),
        draft.keySentenceCount(),
        draft.words().size(),
        0,
        now,
        false,
        1,
        now,
        now);
  }

  public boolean isSaved() {
    return latestRevision > 0;
  }

  public boolean hasDraft() {
    return draftSavedAt != null;
  }

  public boolean isOwnedBy(final Long userId) {
    return ownerId.equals(userId);
  }

  /** A saved lesson keeps showing its last save until the draft is saved too. */
  public VideoLesson withDraft(final LessonContent draft, final Instant now) {
    return isSaved() ? next(latestRevision, now, now) : described(draft, latestRevision, now, now);
  }

  public VideoLesson withoutDraft(final Instant now) {
    return next(latestRevision, null, now);
  }

  public VideoLesson saved(final LessonContent content, final Instant now) {
    return described(content, latestRevision + 1, null, now);
  }

  private VideoLesson next(final int revision, final Instant draftedAt, final Instant now) {
    return new VideoLesson(
        id,
        ownerId,
        videoId,
        title,
        channelName,
        language,
        durationSeconds,
        keySentenceCount,
        wordCount,
        revision,
        draftedAt,
        embedRefused,
        version + 1,
        createdAt,
        now);
  }

  private VideoLesson described(
      final LessonContent content, final int revision, final Instant draftedAt, final Instant now) {
    return new VideoLesson(
        id,
        ownerId,
        videoId,
        content.title(),
        content.channelName(),
        content.language(),
        content.durationSeconds(),
        content.keySentenceCount(),
        content.words().size(),
        revision,
        draftedAt,
        embedRefused,
        version + 1,
        createdAt,
        now);
  }
}
