package io.trellis.assessment.infrastructure.persistence.question;

import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaQuestionRepository implements QuestionRepository {
  private final QuestionJpaRepository questions;
  private final QuestionRevisionJpaRepository revisions;
  private final QuestionEntityMapper mapper;

  @Override
  public Optional<Question> findById(final Long id) {
    return questions.findById(id).map(QuestionEntityMapper::toDomain);
  }

  @Override
  public Map<Long, Question> findByIds(final List<Long> ids) {
    return questions.findAllById(ids).stream()
        .map(QuestionEntityMapper::toDomain)
        .collect(Collectors.toMap(Question::id, Function.identity()));
  }

  @Override
  public Map<Long, QuestionRevision> findRevisionsByIds(final List<Long> revisionIds) {
    return revisions.findAllById(revisionIds).stream()
        .map(mapper::toDomain)
        .collect(Collectors.toMap(QuestionRevision::id, Function.identity()));
  }

  @Override
  public Question create(final Long ownerId, final Long bankId, final Instant now) {
    final QuestionEntity entity = new QuestionEntity();
    entity.setOwnerId(ownerId);
    entity.setBankId(bankId);
    entity.setCurrentRevision(Question.FIRST_REVISION);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return QuestionEntityMapper.toDomain(questions.save(entity));
  }

  @Override
  public void update(final Question next, final int expectedRevision) {
    final int rows =
        questions.updateIfRevisionMatches(
            next.id(), next.bankId(), next.currentRevision(), next.updatedAt(), expectedRevision);
    JdbcSupport.requireUpdated(rows, Question.AGGREGATE_TYPE, next.id());
  }

  @Override
  public QuestionRevision addRevision(
      final Long questionId, final int number, final QuestionBody body, final Instant now) {
    return mapper.toDomain(revisions.save(mapper.toNewRow(questionId, number, body, now)));
  }

  @Override
  public Optional<QuestionRevision> findRevision(final Long questionId, final int number) {
    return revisions.findByQuestionAndNumber(questionId, number).map(mapper::toDomain);
  }

  @Override
  public List<QuestionRevision> findRevisions(final Long questionId, final int limit) {
    return revisions.findNewestOf(questionId, limit).stream().map(mapper::toDomain).toList();
  }
}
