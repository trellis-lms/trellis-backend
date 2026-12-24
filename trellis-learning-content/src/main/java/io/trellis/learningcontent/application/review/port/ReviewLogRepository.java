package io.trellis.learningcontent.application.review.port;

import io.trellis.learningcontent.domain.review.model.ReviewLog;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Port to the append-only {@code review_log}. Runs inside the caller's transaction. */
public interface ReviewLogRepository {

  Optional<ReviewLog> findByClientId(long learnerId, String clientReviewId);

  /** Appends the answer unless its client id was stored first; empty when it was. */
  Optional<ReviewLog> appendIfAbsent(ReviewLog log);

  /** The learner's newest answer, locked, so two undos run one after the other. */
  Optional<ReviewLog> lockNewest(long learnerId);

  void markUndone(long id, Instant undoneAt);

  DayCounts countsOn(long learnerId, LocalDate studyDate);

  /** One card's answers, oldest first; an answer taken back is left out. */
  List<ReviewLog> ofCard(long cardId, long learnerId);
}
