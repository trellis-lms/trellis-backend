package io.trellis.assessment.application.round.port;

import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.application.round.view.RoundHead;
import io.trellis.assessment.application.round.view.RoundReminderView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface RoundRepository {
  /** Stores the round with its audience and returns it with its id. */
  ExamRound create(ExamRound round);

  Optional<ExamRound> findById(Long id);

  /** Holds the round against every other command until the transaction ends. */
  Optional<ExamRound> lockById(Long id);

  /**
   * Holds the round against its commands, but not against other students, until the transaction
   * ends.
   */
  Optional<ExamRound> shareById(Long id);

  /** The student's row, added if missing and held until the transaction ends. */
  RoundParticipant lockParticipant(Long roundId, Long studentId, Instant now);

  /** Notes the first start of the student; later ones change nothing. */
  void markStarted(Long roundId, Long studentId, Instant at);

  /** Writes only if the stored version is the one before {@code next}'s. */
  void update(ExamRound next);

  void replaceAudience(ExamRound round);

  /**
   * Locks and returns up to {@code limit} rounds whose stored state is behind the clock, skipping
   * those another transaction holds.
   */
  List<ExamRound> lockDue(Instant now, int limit);

  List<RoundParticipant> participantsOf(Long roundId);

  /** Writes the alias and restriction of one student, adding the row if there is none. */
  void saveParticipant(Long roundId, RoundParticipant participant, Instant now);

  /** Voids the student's papers in the round, adding the row if there is none. */
  void invalidateParticipant(Long roundId, Long studentId, Instant at);

  /** Stores a reminder and returns its id. */
  Long addReminder(Long roundId, Long sentBy, String text, List<Long> recipientIds, Instant now);

  /** Newest first. */
  List<RoundReminderView> remindersOf(Long roundId);

  /** Scheduled or open rounds of the class at {@code now}, oldest first. */
  List<RoundHead> unfinishedOfClass(Long classId, Instant now);

  /** Whether a round of the exam is scheduled or open at {@code now}. */
  boolean usesExam(Long questionSetId, Instant now);

  /**
   * Every round given to the classes, or to the student by name, that is neither a draft nor
   * cancelled.
   */
  List<ExamRound> givenTo(Long studentId, Collection<Long> classIds);

  /** The student's participant rows, by round id. */
  Map<Long, RoundParticipant> participationOf(Long studentId, Collection<Long> roundIds);

  /**
   * @param actorId null when the schedule did it
   * @param studentId the participant it is about, or null
   */
  void record(
      Long roundId, Long actorId, RoundAction action, Long studentId, String reason, Instant at);

  /** The students with a participant row, by round. */
  Map<Long, Set<Long>> participantIdsOf(Collection<Long> roundIds);

  /** At {@code now}: a paper whose time has passed is not being taken. */
  ParticipantCounts participantCountsOf(Long roundId, Instant now);

  /** The rounds among the ids in the order given. */
  List<ExamRound> findAllById(Collection<Long> ids);
}
