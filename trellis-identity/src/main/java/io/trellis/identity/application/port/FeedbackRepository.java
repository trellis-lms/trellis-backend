package io.trellis.identity.application.port;

import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.identity.domain.feedback.NewFeedback;
import java.time.Instant;

public interface FeedbackRepository {
  /** Stores new feedback and returns its id. */
  Long create(NewFeedback feedback);

  /**
   * Moves the row only if it still holds {@code expectedVersion}, advancing the version by one.
   *
   * @throws io.trellis.common.error.ConcurrentModificationException when it no longer does
   */
  void changeState(Long id, FeedbackState state, long expectedVersion, Instant updatedAt);
}
