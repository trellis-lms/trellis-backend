package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository {
  /** Stores a new attempt and returns it with its id. */
  ExamAttempt create(ExamAttempt attempt);

  /** Holds the attempt against every other writer until the transaction ends. */
  Optional<ExamAttempt> lockById(Long id);

  Optional<ExamAttempt> lockRunning(Long roundId, Long studentId);

  /** How many attempts the student has made in the round, the running one included. */
  int countOf(Long roundId, Long studentId);

  /** Writes only if the stored version is the one before {@code next}'s. */
  void update(ExamAttempt next);

  /** False when the event's client id was already recorded for the attempt. */
  boolean record(AttemptEvent event);

  List<AttemptAnswer> answersOf(Long attemptId);

  /** Whether any of the student's papers holds one of these question revisions. */
  boolean hasPaperWith(Long studentId, List<Long> questionRevisionIds);
}
