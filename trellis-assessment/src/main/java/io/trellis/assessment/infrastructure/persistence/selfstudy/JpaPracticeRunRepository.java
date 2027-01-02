package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPracticeRunRepository implements PracticeRunRepository {
  private final SelfStudyRunJpaRepository runs;
  private final SelfStudyEntityMapper mapper;
  private final SelfStudyRunAnswerJpaRepository answers;
  private final SelfStudyRunChoiceJpaRepository choices;

  @Override
  public Optional<PracticeRun> append(final PracticeRun run) {
    return runs
        .insertIfAbsent(
            run.setId(),
            run.learnerId(),
            run.clientRunId(),
            run.score(),
            run.practisedAt(),
            run.recordedAt())
        .stream()
        .findFirst()
        .map(
            id -> {
              saveAnswers(id, run.answers());
              return id;
            })
        .map(
            id ->
                new PracticeRun(
                    id,
                    run.setId(),
                    run.learnerId(),
                    run.clientRunId(),
                    run.score(),
                    run.answers(),
                    run.practisedAt(),
                    run.recordedAt()));
  }

  @Override
  public Optional<PracticeRun> findByClientId(final Long learnerId, final String clientRunId) {
    return runs.findByClientId(learnerId, clientRunId)
        .map(row -> mapper.toDomain(row, answers.ofRun(row.getId())));
  }

  @Override
  public void deleteOfSet(final Long setId) {
    choices.deleteOfSet(setId);
    answers.deleteOfSet(setId);
    runs.deleteOfSet(setId);
  }

  private void saveAnswers(final Long runId, final List<PracticeRunAnswer> given) {
    final List<SelfStudyRunAnswerEntity> rows = new ArrayList<>();
    final List<SelfStudyRunChoiceEntity> chosen = new ArrayList<>();
    for (int position = 0; position < given.size(); position++) {
      final PracticeRunAnswer answer = given.get(position);
      rows.add(mapper.toEntity(runId, position, answer));
      for (final String choiceId : answer.choiceIds()) {
        chosen.add(mapper.toEntity(runId, position, choiceId));
      }
    }
    answers.saveAll(rows);
    choices.saveAll(chosen);
  }
}
