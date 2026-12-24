package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaAttemptRepository implements AttemptRepository {
  private final ExamAttemptJpaRepository attempts;
  private final ExamAttemptAnswerJpaRepository answers;
  private final ExamAttemptEventJpaRepository events;
  private final AttemptEntityMapper mapper;

  @Override
  public ExamAttempt create(final ExamAttempt attempt) {
    return mapper.toDomain(attempts.saveAndFlush(mapper.toEntity(attempt)));
  }

  @Override
  public Optional<ExamAttempt> lockById(final Long id) {
    return attempts.lockById(id).map(mapper::toDomain);
  }

  @Override
  public Optional<ExamAttempt> lockRunning(final Long roundId, final Long studentId) {
    return attempts.lockRunning(roundId, studentId).map(mapper::toDomain);
  }

  @Override
  public int countOf(final Long roundId, final Long studentId) {
    return Math.toIntExact(attempts.countOf(roundId, studentId));
  }

  @Override
  public void update(final ExamAttempt next) {
    final int updated = attempts.updateIfVersionMatches(mapper.toEntity(next));
    JdbcSupport.requireUpdated(updated, ExamAttempt.AGGREGATE_TYPE, next.id());
  }

  @Override
  public boolean record(final AttemptEvent event) {
    return events.insert(
            event.attemptId(),
            event.kind().name(),
            event.clientEventId(),
            event.leftAt(),
            event.returnedAt(),
            event.client().address(),
            event.client().userAgent(),
            event.at())
        > 0;
  }

  @Override
  public List<AttemptAnswer> answersOf(final Long attemptId) {
    return answers.ofAttempt(attemptId).stream().map(mapper::toAnswer).toList();
  }

  @Override
  public boolean hasPaperWith(final Long studentId, final List<Long> questionRevisionIds) {
    return attempts.hasPaperWith(studentId, questionRevisionIds.toArray(Long[]::new));
  }
}
