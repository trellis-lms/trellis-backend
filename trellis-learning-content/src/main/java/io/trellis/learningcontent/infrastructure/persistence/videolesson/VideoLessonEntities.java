package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;

/** The one place that converts between the lesson and its row (ADR 0004). */
final class VideoLessonEntities {
  private VideoLessonEntities() {}

  static VideoLesson toDomain(final VideoLessonEntity entity) {
    return new VideoLesson(
        entity.getId(),
        entity.getOwnerId(),
        entity.getYoutubeVideoId(),
        entity.getTitle(),
        entity.getChannelName(),
        entity.getLanguage(),
        entity.getDurationSeconds(),
        entity.getKeySentenceCount(),
        entity.getWordCount(),
        entity.getLatestRevision(),
        entity.getDraftSavedAt(),
        entity.isEmbedRefused(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static String searchText(final VideoLesson lesson) {
    return SearchText.ofParts(lesson.title(), lesson.channelName());
  }
}
