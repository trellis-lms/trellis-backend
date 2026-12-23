package io.trellis.assessment.infrastructure.persistence.questionset;

import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaQuestionSetRepository implements QuestionSetRepository {
  private final QuestionSetJpaRepository questionSets;
  private final QuestionSetRevisionJpaRepository revisions;
  private final QuestionSetRevisionItemJpaRepository items;
  private final QuestionSetEntityMapper mapper;

  @Override
  public Optional<QuestionSet> findById(final Long id) {
    return questionSets.findById(id).map(QuestionSetEntityMapper::toDomain);
  }

  @Override
  public boolean existsById(final Long id) {
    return questionSets.existsById(id);
  }

  @Override
  public QuestionSet create(final Long ownerId, final Long bankId, final Instant now) {
    final QuestionSetEntity entity = new QuestionSetEntity();
    entity.setOwnerId(ownerId);
    entity.setBankId(bankId);
    entity.setLatestRevision(QuestionSet.FIRST_REVISION);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return QuestionSetEntityMapper.toDomain(questionSets.save(entity));
  }

  @Override
  public void update(final QuestionSet next, final int expectedRevision) {
    final int rows =
        questionSets.updateIfRevisionMatches(
            next.id(), next.bankId(), next.latestRevision(), next.updatedAt(), expectedRevision);
    JdbcSupport.requireUpdated(rows, QuestionSet.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void addRevision(final QuestionSetRevision revision, final List<RevisionItem> added) {
    final Long revisionId = revisions.save(mapper.toNewRow(revision)).getId();
    items.saveAll(
        added.stream().map(item -> QuestionSetEntityMapper.toNewRow(revisionId, item)).toList());
  }

  @Override
  public Optional<QuestionSetRevision> findRevision(final Long questionSetId, final int number) {
    return revisions.findByNumber(questionSetId, number).map(mapper::toDomain);
  }

  @Override
  public List<QuestionSetRevision> findRevisions(final Long questionSetId, final int limit) {
    return revisions.findNewest(questionSetId, limit).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<RevisionItem> findItems(final Long revisionId) {
    return items.findByRevision(revisionId).stream()
        .map(QuestionSetEntityMapper::toDomain)
        .toList();
  }
}
