package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPracticeRunRepository implements PracticeRunRepository {
  private final SelfStudyRunJpaRepository runs;
  private final SelfStudyEntityMapper mapper;

  @Override
  public Optional<PracticeRun> append(final PracticeRun run) {
    return runs
        .insertIfAbsent(
            run.setId(),
            run.learnerId(),
            run.clientRunId(),
            run.score(),
            mapper.write(run.outcomes()),
            run.practisedAt(),
            run.recordedAt())
        .stream()
        .findFirst()
        .map(
            id ->
                new PracticeRun(
                    id,
                    run.setId(),
                    run.learnerId(),
                    run.clientRunId(),
                    run.score(),
                    run.outcomes(),
                    run.practisedAt(),
                    run.recordedAt()));
  }

  @Override
  public Optional<PracticeRun> findByClientId(final Long learnerId, final String clientRunId) {
    return runs.findByClientId(learnerId, clientRunId).map(mapper::toDomain);
  }

  @Override
  public void deleteOfSet(final Long setId) {
    runs.deleteOfSet(setId);
  }
}
