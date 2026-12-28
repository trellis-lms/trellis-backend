package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository {
  /** Stores a new attempt and returns it with its id. */
  ExamAttempt create(ExamAttempt attempt);

  /** Holds the attempt against every other writer until the transaction ends. */
  Optional<ExamAttempt> lockById(Long id);

  Optional<ExamAttempt> lockRunning(Long roundId, Taker taker);

  /** The round of an attempt, read without loading or holding it. */
  Optional<Long> roundIdOf(Long attemptId);

  /** What happened to the attempt, oldest first. */
  List<AttemptEvent> eventsOf(Long attemptId);

  /** How many attempts the seat has made in the round, the running one included. */
  int countOf(Long roundId, Taker taker);

  /** Writes only if the stored version is the one before {@code next}'s. */
  void update(ExamAttempt next);

  /** False when the event's client id was already recorded for the attempt. */
  boolean record(AttemptEvent event);

  /**
   * Clears the address and user agent of up to {@code limit} events whose round stopped before
   * {@code cutoff}, and returns how many it cleared.
   */
  int clearAddresses(Instant cutoff, int limit);

  List<AttemptAnswer> answersOf(Long attemptId);

  /** The answers of all these papers; one that cannot be read comes back without a response. */
  List<MarkingAnswer> answersForMarking(Collection<Long> attemptIds);

  /** Adds or replaces the answer to one question. */
  void saveAnswer(Long attemptId, AttemptAnswer answer);

  /**
   * Running papers that may no longer be written, past their deadline or left by a round ended
   * early, in id order after the given one.
   */
  List<Long> dueAfter(Instant cutoff, long afterId, int limit);

  /** Empty when the paper is unknown or another transaction holds it. */
  Optional<ExamAttempt> lockByIdIfFree(Long id);

  List<Long> runningIdsOf(Long roundId);

  List<ExamAttempt> lockRunningOfRound(Long roundId);

  /** Every attempt of these seats in the round, held in id order. */
  List<ExamAttempt> lockOfTakers(Long roundId, Collection<Taker> takers);

  /**
   * Locks up to {@code limit} handed-in attempts that have no grade, skipping those another
   * transaction holds.
   */
  List<ExamAttempt> lockUnscored(int limit);

  List<ExamAttempt> ofRound(Long roundId);

  /** Every attempt of these seats in the round, oldest first. */
  List<ExamAttempt> ofTakers(Long roundId, Collection<Taker> takers);

  /** The seat's attempts in the rounds, oldest first. */
  List<ExamAttempt> ofTaker(Taker taker, Collection<Long> roundIds);

  /** Whether any of the seat's papers holds one of these question revisions. */
  boolean hasPaperWith(Taker taker, List<Long> questionRevisionIds);
}
