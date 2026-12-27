package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.application.attempt.port.AttemptBindingRepository;
import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.DeviceEvent;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaAttemptBindingRepository implements AttemptBindingRepository {
  private final ExamAttemptBindingJpaRepository bindings;
  private final ExamDeviceEventJpaRepository events;

  @Override
  public Optional<AttemptBinding> findByAttempt(final Long attemptId) {
    return bindings.ofAttempt(attemptId).map(JpaAttemptBindingRepository::toDomain);
  }

  @Override
  public List<AttemptBinding> findByAttempts(final Collection<Long> attemptIds) {
    if (attemptIds.isEmpty()) {
      return List.of();
    }
    return bindings.ofAttempts(attemptIds.toArray(Long[]::new)).stream()
        .map(JpaAttemptBindingRepository::toDomain)
        .toList();
  }

  @Override
  public void create(final AttemptBinding binding, final Instant at) {
    final ExamAttemptBindingEntity row = new ExamAttemptBindingEntity();
    row.setAttemptId(binding.attemptId());
    row.setSessionId(binding.sessionId());
    row.setDeviceHash(binding.deviceHash());
    row.setCreatedAt(at);
    row.setUpdatedAt(at);
    bindings.saveAndFlush(row);
  }

  @Override
  public void update(final AttemptBinding binding, final Instant at) {
    bindings.rebind(binding.attemptId(), binding.sessionId(), binding.deviceHash(), at);
  }

  @Override
  public void grantRecovery(final Long attemptId, final Long actorId, final Instant at) {
    bindings.grantRecovery(attemptId, actorId, at);
  }

  @Override
  public void record(final DeviceEvent event) {
    events.insert(
        event.attemptId(),
        event.roundId(),
        event.taker().studentId(),
        event.taker().guestId(),
        event.kind().name(),
        event.sessionId(),
        event.deviceHash(),
        event.actorId(),
        event.reason(),
        event.at());
  }

  private static AttemptBinding toDomain(final ExamAttemptBindingEntity row) {
    return new AttemptBinding(
        row.getAttemptId(),
        row.getSessionId(),
        row.getDeviceHash(),
        row.getRecoveryGrantedAt() != null);
  }
}
