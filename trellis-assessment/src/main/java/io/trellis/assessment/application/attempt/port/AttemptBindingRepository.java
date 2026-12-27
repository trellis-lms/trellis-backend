package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.DeviceEvent;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Bindings of timed exam attempts and what happened to them. */
public interface AttemptBindingRepository {
  /** Empty for a paper that is not bound, such as an untimed one. */
  Optional<AttemptBinding> findByAttempt(Long attemptId);

  List<AttemptBinding> findByAttempts(Collection<Long> attemptIds);

  void create(AttemptBinding binding, Instant at);

  /** Writes the session and browser and uses up a pending recovery. */
  void update(AttemptBinding binding, Instant at);

  void grantRecovery(Long attemptId, Long actorId, Instant at);

  void record(DeviceEvent event);
}
