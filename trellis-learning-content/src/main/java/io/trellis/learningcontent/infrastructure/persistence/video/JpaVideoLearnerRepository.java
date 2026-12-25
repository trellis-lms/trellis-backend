package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.VideoLearnerRepository;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements {@link VideoLearnerRepository}. First-time creation uses {@code INSERT ... ON CONFLICT
 * DO NOTHING} followed by {@code SELECT}, so concurrent first requests for the same signed-in user
 * converge on one row without burning sequence values on later reads.
 */
@Repository
@RequiredArgsConstructor
class JpaVideoLearnerRepository implements VideoLearnerRepository {
  private final VideoLearnerJpaRepository learners;

  @Override
  public VideoLearner findOrCreate(final VideoLearner draft) {
    final Optional<VideoLearnerEntity> existing = learners.findByUserId(draft.userId());
    if (existing.isPresent()) {
      return toDomain(existing.get());
    }
    learners.insertIfAbsent(
        draft.userId(),
        draft.timeZone(),
        draft.sentenceCardsAutomatic(),
        draft.sentenceCardsPerDay(),
        draft.createdAt());
    return learners
        .findByUserId(draft.userId())
        .map(JpaVideoLearnerRepository::toDomain)
        .orElseThrow(
            () ->
                new IllegalStateException(
                    LearningContentMessages.VIDEO_LEARNER_VANISHED_AFTER_INSERT));
  }

  @Override
  public void updateTimeZone(final VideoLearner next) {
    final int rows = learners.overwriteTimeZone(next.id(), next.timeZone(), next.updatedAt());
    JdbcSupport.requireUpdated(rows, VideoLearner.AGGREGATE_TYPE, String.valueOf(next.id()));
  }

  @Override
  public boolean updateStudySettings(final VideoLearner next) {
    return learners.updateStudySettings(
            next.id(),
            next.sentenceCardsAutomatic(),
            next.sentenceCardsPerDay(),
            next.dailyGoalMinutes(),
            next.updatedAt(),
            next.version() - 1)
        > 0;
  }

  private static VideoLearner toDomain(final VideoLearnerEntity row) {
    return new VideoLearner(
        row.getId(),
        row.getUserId(),
        row.getTimeZone(),
        row.isSentenceCardsAutomatic(),
        row.getSentenceCardsPerDay(),
        row.getDailyGoalMinutes(),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getVersion());
  }
}
