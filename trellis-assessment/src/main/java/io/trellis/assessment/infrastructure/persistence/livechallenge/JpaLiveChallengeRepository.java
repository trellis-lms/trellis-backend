package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaLiveChallengeRepository implements LiveChallengeRepository {
  private final LiveChallengeJpaRepository rooms;
  private final LiveChallengeQuestionJpaRepository questions;
  private final LiveChallengePlayerJpaRepository players;
  private final LiveChallengeAnswerJpaRepository answers;
  private final LiveChallengeEntityMapper mapper;

  @Override
  public Optional<Long> create(final LiveChallenge draft, final List<Long> questionRevisionIds) {
    final Optional<Long> id =
        rooms.insertUnlessClassHasOne(
            draft.classId(),
            draft.ownerId(),
            draft.questionSetId(),
            draft.revision(),
            draft.rules().secondsPerQuestion(),
            draft.rules().speedPoints(),
            draft.rules().showLeaderboard(),
            draft.questionCount(),
            draft.skippedCount(),
            draft.createdAt());
    id.ifPresent(created -> questions.insertAll(created, questionRevisionIds.toArray(Long[]::new)));
    return id;
  }

  @Override
  public Optional<LiveChallenge> findById(final Long id) {
    return rooms.byId(id).map(mapper::toDomain);
  }

  @Override
  public List<LiveChallenge> unfinishedOfClass(final Long classId) {
    return rooms.unfinishedOfClass(classId).stream().map(mapper::toDomain).toList();
  }

  @Override
  public Optional<LiveChallenge> takeOver(final Long id) {
    return rooms.takeOver(id).map(mapper::toDomain);
  }

  @Override
  public List<LiveQuestionSlot> questionsOf(final Long id) {
    return questions.ofChallenge(id).stream().map(mapper::toSlot).toList();
  }

  @Override
  public List<LiveParticipant> participantsOf(final Long id) {
    return players.ofChallenge(id).stream().map(mapper::toParticipant).toList();
  }

  @Override
  public Optional<LiveParticipant> participantOf(final Long id, final Long studentId) {
    return players.one(id, studentId).map(mapper::toParticipant);
  }

  @Override
  public boolean seat(
      final Long id,
      final long epoch,
      final Collection<Long> studentIds,
      final int seats,
      final Instant now) {
    if (players.lockRoom(id, epoch).isEmpty()) {
      return false;
    }
    players.seat(id, studentIds.toArray(Long[]::new), seats, now);
    return true;
  }

  @Override
  public boolean prepare(final Long id, final long epoch, final int position, final Instant now) {
    return rooms.prepare(id, epoch, position, now) == 1;
  }

  @Override
  public boolean open(
      final Long id,
      final long epoch,
      final int position,
      final Instant openedAt,
      final Instant closesAt) {
    return rooms.open(id, epoch, position) == 1
        && questions.open(id, epoch, position, openedAt, closesAt) == 1;
  }

  @Override
  public boolean closing(final Long id, final long epoch, final int position) {
    return rooms.closing(id, epoch, position) == 1;
  }

  @Override
  public boolean reveal(
      final Long id,
      final long epoch,
      final int position,
      final boolean voided,
      final Instant now) {
    if (rooms.reveal(id, epoch, position) != 1
        || questions.close(id, epoch, position, voided, now) != 1) {
      return false;
    }
    if (!voided) {
      players.addPoints(id, epoch, position);
    }
    return true;
  }

  @Override
  public boolean finish(
      final Long id, final long epoch, final LiveChallengePhase end, final Instant now) {
    return rooms.finish(id, epoch, end.name(), now) == 1;
  }

  @Override
  public boolean pause(final Long id, final long epoch, final boolean paused) {
    return rooms.pause(id, epoch, paused) > 0;
  }

  @Override
  public boolean teacherSeen(final Long id, final long epoch, final Instant now) {
    return rooms.teacherSeen(id, epoch, now) == 1;
  }

  @Override
  public boolean remove(final Long id, final long epoch, final Long studentId, final Instant now) {
    return players.remove(id, epoch, studentId, now) == 1;
  }

  @Override
  public List<LiveSubmission> store(
      final Long id, final long epoch, final int position, final List<LiveSubmission> submitted) {
    answers.insertAll(id, epoch, position, mapper.toRows(submitted));
    return answers
        .ofStudents(
            id, position, submitted.stream().map(LiveSubmission::studentId).toArray(Long[]::new))
        .stream()
        .map(mapper::toSubmission)
        .toList();
  }

  @Override
  public List<LiveSubmission> answersAt(final Long id, final int position) {
    return answers.ofPosition(id, position).stream().map(mapper::toSubmission).toList();
  }

  @Override
  public List<LiveSubmission> answersOf(final Long id) {
    return answers.ofChallenge(id).stream().map(mapper::toSubmission).toList();
  }

  @Override
  public List<LiveSubmission> answersOfStudent(final Long id, final Long studentId) {
    return answers.ofStudent(id, studentId).stream().map(mapper::toSubmission).toList();
  }

  @Override
  public List<Long> closingPast(
      final Instant createdBefore,
      final Instant seenBefore,
      final Long classId,
      final Collection<Long> held) {
    return rooms.closingPast(createdBefore, seenBefore, classId, held.toArray(Long[]::new));
  }

  @Override
  public List<Long> expire(
      final Instant now,
      final Instant createdBefore,
      final Instant seenBefore,
      final Long classId,
      final Collection<Long> held) {
    final List<Long> ended =
        rooms.expire(now, createdBefore, seenBefore, classId, held.toArray(Long[]::new));
    if (!ended.isEmpty()) {
      questions.voidOpen(ended.toArray(Long[]::new), now);
    }
    return ended;
  }
}
