package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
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
  public void record(
      final Long roundId,
      final Long actorId,
      final RoundAction action,
      final Long studentId,
      final String reason,
      final Instant at) {
    final ExamRoundEventEntity row = new ExamRoundEventEntity();
    row.setRoundId(roundId);
    row.setActorId(actorId);
    row.setAction(action.name());
    row.setStudentId(studentId);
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
  public Map<Long, Set<Long>> participantIdsOf(final Collection<Long> roundIds) {
    if (roundIds.isEmpty()) {
      return Map.of();
    }
    return participants.ofRounds(roundIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.groupingBy(
                ExamRoundParticipantEntity::getRoundId,
                Collectors.mapping(ExamRoundParticipantEntity::getStudentId, Collectors.toSet())));
  }

  @Override
  public ParticipantCounts participantCountsOf(final Long roundId) {
    final ExamRoundParticipantJpaRepository.CountRow row = participants.countsOf(roundId);
    return new ParticipantCounts(row.getStarted().intValue(), row.getTaking().intValue());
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
