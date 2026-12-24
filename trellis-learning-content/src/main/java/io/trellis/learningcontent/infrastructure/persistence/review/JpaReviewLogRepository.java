package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.application.review.port.DayCounts;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Implements {@link ReviewLogRepository}. */
@Repository
@RequiredArgsConstructor
class JpaReviewLogRepository implements ReviewLogRepository {
  private final ReviewLogJpaRepository logs;
  private final JsonMapper json;

  @Override
  public Optional<ReviewLog> findByClientId(final long learnerId, final String clientReviewId) {
    return logs.findByClientId(learnerId, clientReviewId).map(this::toDomain);
  }

  @Override
  public Optional<ReviewLog> appendIfAbsent(final ReviewLog log) {
    final List<Long> ids =
        logs.insertIfAbsent(
            log.learnerId(),
            log.cardId(),
            log.clientReviewId(),
            log.cardType().name(),
            log.word(),
            log.rating().name(),
            log.stateBefore().name(),
            log.stateAfter().name(),
            log.reviewedAt(),
            log.studyDate(),
            log.elapsedDays(),
            log.scheduledDays(),
            log.dueAfter(),
            log.durationMs(),
            log.algorithmVersion(),
            ReviewEntities.scheduleJson(log.scheduleBefore(), json),
            log.versionAfter());
    if (ids.isEmpty()) {
      return Optional.empty();
    }
    return logs.findByClientId(log.learnerId(), log.clientReviewId()).map(this::toDomain);
  }

  @Override
  public Optional<ReviewLog> lockNewest(final long learnerId) {
    return logs.lockNewest(learnerId).map(this::toDomain);
  }

  @Override
  public void markUndone(final long id, final Instant undoneAt) {
    logs.markUndone(id, undoneAt);
  }

  @Override
  public DayCounts countsOn(final long learnerId, final LocalDate studyDate) {
    final ReviewLogJpaRepository.DayCountsRow row = logs.countsOn(learnerId, studyDate);
    return new DayCounts(
        row.getNewDone().intValue(),
        row.getNewSentencesDone().intValue(),
        row.getReviewsDone().intValue());
  }

  @Override
  public List<ReviewLog> ofCard(final long cardId, final long learnerId) {
    return logs.ofCard(cardId, learnerId).stream().map(this::toDomain).toList();
  }

  private ReviewLog toDomain(final ReviewLogEntity row) {
    return ReviewEntities.toDomain(row, json);
  }
}
