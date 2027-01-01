package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPracticeSetRepository implements PracticeSetRepository {
  private final SelfStudySetJpaRepository sets;
  private final SelfStudyEntityMapper mapper;

  @Override
  public PracticeSet create(final PracticeSet set) {
    final SelfStudySetEntity entity = new SelfStudySetEntity();
    entity.setLearnerId(set.learnerId());
    entity.setTitle(set.title());
    entity.setSubject(set.subject());
    entity.setExamText(set.text());
    entity.setQuestions(mapper.write(set.questions()));
    entity.setNextQuestionNumber(set.questions().nextNumber());
    entity.setVersion(set.version());
    entity.setCreatedAt(set.createdAt());
    entity.setUpdatedAt(set.updatedAt());
    entity.setActivityAt(set.updatedAt());
    return mapper.toDomain(sets.save(entity));
  }

  @Override
  public Optional<PracticeSet> findOwned(final Long id, final Long learnerId) {
    return sets.findOwned(id, learnerId).map(mapper::toDomain);
  }

  @Override
  public Optional<PracticeSet> lockOwned(final Long id, final Long learnerId) {
    return sets.lockOwned(id, learnerId).map(mapper::toDomain);
  }

  @Override
  public Optional<PracticeSet> lockIfFree(final Long id) {
    return sets.lockIfFree(id).map(mapper::toDomain);
  }

  @Override
  public void update(final PracticeSet next) {
    final int rows =
        sets.updateIfVersionMatches(
            next.id(),
            next.title(),
            next.subject(),
            next.text(),
            mapper.write(next.questions()),
            next.questions().nextNumber(),
            next.version(),
            next.updatedAt());
    JdbcSupport.requireUpdated(rows, PracticeSet.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void notePractice(final Long id, final Instant practisedAt, final Integer score) {
    sets.notePractice(id, practisedAt, score);
  }

  @Override
  public void delete(final Long id) {
    sets.deleteRow(id);
  }
}
