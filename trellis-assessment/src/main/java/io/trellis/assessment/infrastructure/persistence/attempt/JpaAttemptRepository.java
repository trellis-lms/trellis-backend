package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.Collection;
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
  public Optional<Long> roundIdOf(final Long attemptId) {
    return attempts.roundIdOf(attemptId);
  }

  @Override
  public List<AttemptEvent> eventsOf(final Long attemptId) {
    return events.ofAttempt(attemptId).stream()
        .map(
            row ->
                new AttemptEvent(
                    attemptId,
                    AttemptEventKind.valueOf(row.getKind()),
                    null,
                    row.getLeftAt(),
                    row.getReturnedAt(),
                    new AttemptClient(row.getAddress(), row.getUserAgent()),
                    row.getCreatedAt()))
        .toList();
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
  public int clearAddresses(final Instant cutoff, final int limit) {
    return events.clearAddresses(cutoff, limit);
  }

  @Override
  public List<AttemptAnswer> answersOf(final Long attemptId) {
    return answers.ofAttempt(attemptId).stream().map(mapper::toAnswer).toList();
  }

  @Override
  public List<MarkingAnswer> answersForMarking(final Collection<Long> attemptIds) {
    if (attemptIds.isEmpty()) {
      return List.of();
    }
    return answers.ofAttempts(attemptIds.toArray(Long[]::new)).stream()
        .map(mapper::toMarkingAnswer)
        .toList();
  }

  @Override
  public void saveAnswer(final Long attemptId, final AttemptAnswer answer) {
    answers.upsert(
        attemptId,
        answer.questionRevisionId(),
        mapper.write(answer.response()),
        answer.version(),
        answer.savedAt());
  }

  @Override
  public List<ExamAttempt> lockOverdue(final Instant cutoff, final int limit) {
    return attempts.lockOverdue(cutoff, limit).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<ExamAttempt> lockRunningOfRound(final Long roundId) {
    return attempts.lockRunningOfRound(roundId).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<ExamAttempt> lockOfStudents(final Long roundId, final Collection<Long> studentIds) {
    if (studentIds.isEmpty()) {
      return List.of();
    }
    return attempts.lockOfStudents(roundId, studentIds.toArray(Long[]::new)).stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public List<ExamAttempt> lockUnscored(final int limit) {
    return attempts.lockUnscored(limit).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<ExamAttempt> ofRound(final Long roundId) {
    return attempts.ofRound(roundId).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<ExamAttempt> ofStudent(final Long studentId, final Collection<Long> roundIds) {
    if (roundIds.isEmpty()) {
      return List.of();
    }
    return attempts.ofStudent(studentId, roundIds.toArray(Long[]::new)).stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public boolean hasPaperWith(final Long studentId, final List<Long> questionRevisionIds) {
    return attempts.hasPaperWith(studentId, questionRevisionIds.toArray(Long[]::new));
  }
}
