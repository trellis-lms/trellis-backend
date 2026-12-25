package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.application.round.view.RoundHead;
import io.trellis.assessment.application.round.view.RoundReminderView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaRoundRepository implements RoundRepository {
  private final ExamRoundJpaRepository rounds;
  private final ExamRoundClassJpaRepository classes;
  private final ExamRoundStudentJpaRepository students;
  private final ExamRoundParticipantJpaRepository participants;
  private final ExamRoundEventJpaRepository events;
  private final ExamRoundReminderJpaRepository reminders;
  private final RoundRows rows;
  private final JsonMapper json;

  @Override
  public ExamRound create(final ExamRound round) {
    final ExamRoundEntity saved = rounds.saveAndFlush(RoundEntityMapper.toEntity(round));
    final ExamRound created =
        RoundEntityMapper.toRound(
            saved, round.settings().classIds(), round.settings().studentIds());
    insertAudience(created);
    return created;
  }

  @Override
  public Optional<ExamRound> findById(final Long id) {
    return rounds.findById(id).map(row -> rows.toRounds(List.of(row)).getFirst());
  }

  @Override
  public Optional<ExamRound> lockById(final Long id) {
    return rounds.lockById(id).map(row -> rows.toRounds(List.of(row)).getFirst());
  }

  @Override
  public Optional<ExamRound> shareById(final Long id) {
    return rounds.shareById(id).map(row -> rows.toRounds(List.of(row)).getFirst());
  }

  @Override
  public RoundParticipant lockParticipant(
      final Long roundId, final Taker taker, final Instant now) {
    participants.insertIfAbsent(roundId, taker.studentId(), taker.guestId(), now);
    return RoundEntityMapper.toParticipant(
        participants.lock(roundId, taker.studentId(), taker.guestId()));
  }

  @Override
  public void enterThroughLink(final Long roundId, final Taker taker) {
    participants.enterThroughLink(
        roundId, taker.studentId(), taker.guestId(), RoundSeatEntry.LINK.name());
  }

  @Override
  public void markStarted(final Long roundId, final Taker taker, final Instant at) {
    participants.markStarted(roundId, taker.studentId(), taker.guestId(), at);
  }

  @Override
  public List<ExamRound> findAllById(final Collection<Long> ids) {
    final Map<Long, ExamRoundEntity> found =
        rounds.findAllById(ids).stream()
            .collect(Collectors.toMap(ExamRoundEntity::getId, row -> row));
    return rows.toRounds(ids.stream().filter(found::containsKey).map(found::get).toList());
  }

  @Override
  public void update(final ExamRound next) {
    final int updated =
        rounds.updateIfVersionMatches(
            RoundEntityMapper.toEntity(next),
            json.writeValueAsString(next.settings().instructions()),
            json.writeValueAsString(next.settings().notice()));
    JdbcSupport.requireUpdated(updated, ExamRound.AGGREGATE_TYPE, next.id());
  }

  @Override
  public List<ExamRound> lockDue(final Instant now, final int limit) {
    return rows.toRounds(rounds.lockDue(now, limit));
  }

  @Override
  public List<RoundParticipant> participantsOf(final Long roundId) {
    return participants.ofRound(roundId).stream().map(RoundEntityMapper::toParticipant).toList();
  }

  @Override
  public List<RoundParticipant> participantsOf(final Long roundId, final Collection<Taker> takers) {
    return participants.ofSeats(roundId, SeatIds.students(takers), SeatIds.guests(takers)).stream()
        .map(RoundEntityMapper::toParticipant)
        .toList();
  }

  @Override
  public List<RoundParticipant> aliasedParticipantsOf(final Long roundId) {
    return participants.aliased(roundId).stream().map(RoundEntityMapper::toParticipant).toList();
  }

  @Override
  public void saveParticipant(
      final Long roundId, final RoundParticipant participant, final Instant now) {
    final Taker taker = participant.taker();
    participants.insertIfAbsent(roundId, taker.studentId(), taker.guestId(), now);
    participants.setAliasAndRestriction(
        roundId,
        taker.studentId(),
        taker.guestId(),
        participant.alias(),
        participant.restrictedAt());
  }

  @Override
  public void invalidateParticipant(final Long roundId, final Taker taker, final Instant at) {
    participants.insertIfAbsent(roundId, taker.studentId(), taker.guestId(), at);
    participants.invalidate(roundId, taker.studentId(), taker.guestId(), at);
  }

  @Override
  public Long addReminder(
      final Long roundId,
      final Long sentBy,
      final String text,
      final List<Long> recipientIds,
      final Instant now) {
    final ExamRoundReminderEntity row = new ExamRoundReminderEntity();
    row.setRoundId(roundId);
    row.setText(text);
    row.setSentBy(sentBy);
    row.setSentAt(now);
    row.setRecipientIds(recipientIds);
    return reminders.save(row).getId();
  }

  @Override
  public List<RoundReminderView> remindersOf(final Long roundId) {
    return reminders.ofRound(roundId).stream().map(RoundEntityMapper::toReminderView).toList();
  }

  @Override
  public List<RoundHead> unfinishedOfClass(final Long classId, final Instant now) {
    return rounds.unfinishedOfClass(classId, now).stream()
        .map(row -> new RoundHead(row.getId(), row.getName()))
        .toList();
  }

  @Override
  public boolean usesExam(final Long questionSetId, final Instant now) {
    return rounds.usesExam(questionSetId, now);
  }

  @Override
  public List<ExamRound> givenTo(final Long studentId, final Collection<Long> classIds) {
    return rows.toRounds(rounds.givenTo(studentId, classIds.toArray(Long[]::new)));
  }

  @Override
  public Map<Long, RoundParticipant> participationOf(
      final Taker taker, final Collection<Long> roundIds) {
    if (roundIds.isEmpty()) {
      return Map.of();
    }
    return participants
        .ofTaker(taker.studentId(), taker.guestId(), roundIds.toArray(Long[]::new))
        .stream()
        .collect(
            Collectors.toMap(
                ExamRoundParticipantEntity::getRoundId, RoundEntityMapper::toParticipant));
  }

  @Override
  public void record(
      final Long roundId,
      final Long actorId,
      final RoundAction action,
      final Taker taker,
      final String reason,
      final Instant at) {
    final ExamRoundEventEntity row = new ExamRoundEventEntity();
    row.setRoundId(roundId);
    row.setActorId(actorId);
    row.setAction(action.name());
    if (taker != null) {
      row.setStudentId(taker.studentId());
      row.setGuestId(taker.guestId());
    }
    row.setReason(reason);
    row.setCreatedAt(at);
    events.save(row);
  }

  @Override
  public void replaceAudience(final ExamRound round) {
    classes.deleteOfRound(round.id());
    students.deleteOfRound(round.id());
    insertAudience(round);
  }

  @Override
  public Map<Long, Set<Taker>> keptSeatsOf(final Collection<Long> roundIds) {
    if (roundIds.isEmpty()) {
      return Map.of();
    }
    return participants.keptOfRounds(roundIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.groupingBy(
                ExamRoundParticipantEntity::getRoundId,
                Collectors.mapping(
                    row -> RoundEntityMapper.toParticipant(row).taker(), Collectors.toSet())));
  }

  @Override
  public ParticipantCounts participantCountsOf(final Long roundId, final Instant now) {
    final ExamRoundParticipantJpaRepository.CountRow row =
        participants.countsOf(roundId, now.minus(ExamAttempt.GRACE));
    return new ParticipantCounts(row.getStarted().intValue(), row.getTaking().intValue());
  }

  @Override
  public void lockGuestPlaces(final Long roundId) {
    participants.lockGuestPlaces(roundId);
  }

  @Override
  public int guestsStarted(final Long roundId) {
    return participants.guestsStarted(roundId);
  }

  private void insertAudience(final ExamRound round) {
    classes.saveAll(
        round.settings().classIds().stream()
            .map(
                classId -> {
                  final ExamRoundClassEntity row = new ExamRoundClassEntity();
                  row.setRoundId(round.id());
                  row.setClassId(classId);
                  return row;
                })
            .toList());
    students.saveAll(
        round.settings().studentIds().stream()
            .map(
                studentId -> {
                  final ExamRoundStudentEntity row = new ExamRoundStudentEntity();
                  row.setRoundId(round.id());
                  row.setStudentId(studentId);
                  return row;
                })
            .toList());
  }
}
