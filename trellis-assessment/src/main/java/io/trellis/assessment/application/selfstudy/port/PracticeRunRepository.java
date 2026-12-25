package io.trellis.assessment.application.selfstudy.port;

import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import java.util.Optional;

public interface PracticeRunRepository {

  /** Empty when the learner already has a run with this client id. */
  Optional<PracticeRun> append(PracticeRun run);

  Optional<PracticeRun> findByClientId(Long learnerId, String clientRunId);

  void deleteOfSet(Long setId);
}
