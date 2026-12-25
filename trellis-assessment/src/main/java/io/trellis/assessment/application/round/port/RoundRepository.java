package io.trellis.assessment.application.round.port;

import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.application.round.view.RoundHead;
import io.trellis.assessment.application.round.view.RoundReminderView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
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

  /** The seat's row, added if missing and held until the transaction ends. */
  RoundParticipant lockParticipant(Long roundId, Taker taker, Instant now);

  /** Notes the first start of the seat; later ones change nothing. */
  void markStarted(Long roundId, Taker taker, Instant at);

  /** Writes only if the stored version is the one before {@code next}'s. */
  void update(ExamRound next);

  void replaceAudience(ExamRound round);

  /**
   * Locks and returns up to {@code limit} rounds whose stored state is behind the clock, skipping
   * those another transaction holds.
   */
  List<ExamRound> lockDue(Instant now, int limit);

  List<RoundParticipant> participantsOf(Long roundId);

  /** What the round keeps about these seats. */
  List<RoundParticipant> participantsOf(Long roundId, Collection<Taker> takers);

  /** The seats the round names differently. */
  List<RoundParticipant> aliasedParticipantsOf(Long roundId);

  /** Writes the alias and restriction of one seat, adding the row if there is none. */
  void saveParticipant(Long roundId, RoundParticipant participant, Instant now);

  /** Voids the seat's papers in the round, adding the row if there is none. */
  void invalidateParticipant(Long roundId, Taker taker, Instant at);

  /** Stores a reminder and returns its id. */
  Long addReminder(Long roundId, Long sentBy, String text, List<Long> recipientIds, Instant now);

  /** Newest first. */
  List<RoundReminderView> remindersOf(Long roundId);

  /** Scheduled or open rounds of the class at {@code now}, oldest first. */
  List<RoundHead> unfinishedOfClass(Long classId, Instant now);

  /** Whether a round of the exam is scheduled or open at {@code now}. */
  boolean usesExam(Long questionSetId, Instant now);

  /** Marks the seat's row as one that came through the round's link. */
  void enterThroughLink(Long roundId, Taker taker);

  /**
   * Every round given to the classes, or to the student by name, or where the student has a link
   * seat, that is neither a draft nor cancelled.
   */
  List<ExamRound> givenTo(Long studentId, Collection<Long> classIds);

  /** The seat's participant rows, by round id. */
  Map<Long, RoundParticipant> participationOf(Taker taker, Collection<Long> roundIds);

  /**
   * @param actorId null when the schedule did it
   * @param taker the participant it is about, or null
   */
  void record(
      Long roundId, Long actorId, RoundAction action, Taker taker, String reason, Instant at);

  /**
   * The seats that participant rows add to each round's audience, by round id: every row of a class
   * round; of any other, those that came through its link and those restricted, voided or started.
   */
  Map<Long, Set<Taker>> keptSeatsOf(Collection<Long> roundIds);

  /** At {@code now}: a paper whose time has passed is not being taken. */
  ParticipantCounts participantCountsOf(Long roundId, Instant now);

  /** The rounds among the ids in the order given. */
  List<ExamRound> findAllById(Collection<Long> ids);

  /** Held until the transaction ends, so first starts of guests are counted one at a time. */
  void lockGuestPlaces(Long roundId);

  /** The guests who have started the round, the restricted ones left out. */
  int guestsStarted(Long roundId);
}
