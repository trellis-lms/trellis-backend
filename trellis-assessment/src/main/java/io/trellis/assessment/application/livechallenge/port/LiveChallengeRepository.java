package io.trellis.assessment.application.livechallenge.port;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Rooms with their questions, players and answers. Every change of a room names the epoch it was
 * loaded with and changes nothing when another process raised it.
 */
public interface LiveChallengeRepository {
  /** Empty when the class already has an unfinished room. */
  Optional<Long> create(LiveChallenge draft, List<Long> questionRevisionIds);

  Optional<LiveChallenge> findById(Long id);

  List<LiveChallenge> unfinishedOfClass(Long classId);

  /** Raises the epoch and returns the room; empty when it has ended or does not exist. */
  Optional<LiveChallenge> takeOver(Long id);

  List<LiveQuestionSlot> questionsOf(Long id);

  List<LiveParticipant> participantsOf(Long id);

  Optional<LiveParticipant> participantOf(Long id, Long studentId);

  /**
   * Seats those not there yet, in the order given, while fewer than {@code seats} are taken. False
   * when the room is not this process's. Needs a transaction.
   */
  boolean seat(Long id, long epoch, Collection<Long> studentIds, int seats, Instant now);

  boolean prepare(Long id, long epoch, int position, Instant now);

  boolean open(Long id, long epoch, int position, Instant openedAt, Instant closesAt);

  boolean closing(Long id, long epoch, int position);

  /**
   * Ends a question: its points go to the players unless it is voided. False when the room is not
   * this process's or the question is not open.
   */
  boolean reveal(Long id, long epoch, int position, boolean voided, Instant now);

  boolean finish(Long id, long epoch, LiveChallengePhase end, Instant now);

  boolean pause(Long id, long epoch, boolean paused);

  boolean teacherSeen(Long id, long epoch, Instant now);

  boolean remove(Long id, long epoch, Long studentId, Instant now);

  /**
   * Stores what is not there yet and returns what is stored for those students: a resent answer
   * comes back as first stored, one the room did not take is absent.
   */
  List<LiveSubmission> store(Long id, long epoch, int position, List<LiveSubmission> answers);

  List<LiveSubmission> answersAt(Long id, int position);

  List<LiveSubmission> answersOf(Long id);

  List<LiveSubmission> answersOfStudent(Long id, Long studentId);

  /** The closing rooms {@link #expire} would end with the same arguments. */
  List<Long> closingPast(
      Instant createdBefore, Instant seenBefore, Long classId, Collection<Long> held);

  /**
   * Ends the rooms created before {@code createdBefore} or without their teacher since {@code
   * seenBefore}, leaving those in {@code held} alone.
   *
   * @param classId one class, or null for all
   */
  List<Long> expire(
      Instant now, Instant createdBefore, Instant seenBefore, Long classId, Collection<Long> held);
}
