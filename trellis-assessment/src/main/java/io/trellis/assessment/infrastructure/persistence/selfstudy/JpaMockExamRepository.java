package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.MockScore;
import io.trellis.common.page.OffsetPage;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaMockExamRepository implements MockExamRepository {
  private final SelfStudyMockJpaRepository exams;
  private final MockExamEntityMapper mapper;

  @Override
  public MockExam create(final MockExam exam) {
    return mapper.toDomain(exams.saveAndFlush(mapper.toEntity(exam)));
  }

  @Override
  public Optional<MockExam> find(final Long id, final Long setId, final Long learnerId) {
    return exams.findOfSet(id, setId, learnerId).map(mapper::toDomain);
  }

  @Override
  public Optional<MockExam> findByClientId(final Long learnerId, final String clientAttemptId) {
    return exams.findByClientId(learnerId, clientAttemptId).map(mapper::toDomain);
  }

  @Override
  public void save(final MockExam exam) {
    final MockScore score = exam.score();
    JdbcSupport.requireUpdated(
        exams.saveOpen(
            exam.id(),
            mapper.write(exam.answers()),
            exam.submittedAt(),
            score == null ? null : score.points(),
            score == null ? null : score.right(),
            score == null ? null : score.marked()),
        MockExam.AGGREGATE_TYPE,
        exam.id());
  }

  @Override
  public List<MockExam> expired(final Long setId, final Instant limit) {
    return exams.expired(setId, limit).stream().map(mapper::toDomain).toList();
  }

  @Override
  public List<Long> setsWithExpired(final Instant limit, final long afterSetId, final int size) {
    return exams.setsWithExpired(limit, afterSetId, size);
  }

  @Override
  public OffsetPage<MockExam> page(final Long setId, final int page, final int size) {
    return new OffsetPage<>(
        exams.page(setId, size, (long) page * size).stream().map(mapper::toDomain).toList(),
        page,
        size,
        exams.countOfSet(setId));
  }

  @Override
  public void deleteOfSet(final Long setId) {
    exams.deleteOfSet(setId);
  }
}
