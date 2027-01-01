package io.trellis.assessment.application.selfstudy.port;

import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import java.time.Instant;
import java.util.Optional;

public interface PracticeSetRepository {

  PracticeSet create(PracticeSet set);

  Optional<PracticeSet> findOwned(Long id, Long learnerId);

  /** {@link #findOwned} holding the row until the transaction ends. */
  Optional<PracticeSet> lockOwned(Long id, Long learnerId);

  /** Locks the set for a job acting for its learner; empty when another transaction holds it. */
  Optional<PracticeSet> lockIfFree(Long id);

  /** Saves the content when the stored version is still the one before {@code next}'s. */
  void update(PracticeSet next);

  /** Moves the last practice and the best score forward; neither ever goes back. */
  void notePractice(Long id, Instant practisedAt, Integer score);

  void delete(Long id);
}
