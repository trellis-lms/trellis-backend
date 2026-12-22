package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.VideoLearnerRepository;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.time.LocalDate;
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
        draft.dailyNewLimit(),
        draft.dailyReviewLimit(),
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
  public void updateSettings(final VideoLearner next) {
    final int rows =
        learners.overwriteSettings(
            next.id(),
            next.timeZone(),
            next.dailyNewLimit(),
            next.dailyReviewLimit(),
            next.updatedAt());
    JdbcSupport.requireUpdated(rows, VideoLearner.AGGREGATE_TYPE, String.valueOf(next.id()));
  }

  @Override
  public boolean recordStudyDay(
      final Long learnerId, final LocalDate studyDate, final Instant now) {
    return learners.advanceStreak(learnerId, studyDate, now) > 0;
  }

  private static VideoLearner toDomain(final VideoLearnerEntity row) {
    return new VideoLearner(
        row.getId(),
        row.getUserId(),
        row.getTimeZone(),
        row.getDailyNewLimit(),
        row.getDailyReviewLimit(),
        row.getCurrentStreak(),
        row.getLongestStreak(),
        row.getLastStudyDate(),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getVersion());
  }
}
