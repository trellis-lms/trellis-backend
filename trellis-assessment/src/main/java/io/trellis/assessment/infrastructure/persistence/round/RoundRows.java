package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.domain.round.model.ExamRound;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Turns round rows into rounds, reading the audiences of all of them in two queries. */
@Component
@RequiredArgsConstructor
class RoundRows {
  private final ExamRoundClassJpaRepository classes;
  private final ExamRoundStudentJpaRepository students;

  List<ExamRound> toRounds(final List<ExamRoundEntity> rows) {
    if (rows.isEmpty()) {
      return List.of();
    }
    final Long[] ids = rows.stream().map(ExamRoundEntity::getId).toArray(Long[]::new);
    final Map<Long, List<Long>> classIds =
        classes.ofRounds(ids).stream()
            .collect(
                Collectors.groupingBy(
                    ExamRoundClassEntity::getRoundId,
                    Collectors.mapping(ExamRoundClassEntity::getClassId, Collectors.toList())));
    final Map<Long, List<Long>> studentIds =
        students.ofRounds(ids).stream()
            .collect(
                Collectors.groupingBy(
                    ExamRoundStudentEntity::getRoundId,
                    Collectors.mapping(ExamRoundStudentEntity::getStudentId, Collectors.toList())));
    return rows.stream()
        .map(
            row ->
                RoundEntityMapper.toRound(
                    row,
                    classIds.getOrDefault(row.getId(), List.of()),
                    studentIds.getOrDefault(row.getId(), List.of())))
        .toList();
  }
}
