package io.trellis.assessment.application.selfstudy.port;

import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.common.page.OffsetPage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MockExamRepository {

  MockExam create(MockExam exam);

  Optional<MockExam> find(Long id, Long setId, Long learnerId);

  Optional<MockExam> findByClientId(Long learnerId, String clientAttemptId);

  /** Saves the answers and, once handed in, the time and score. */
  void save(MockExam exam);

  /** Open exams of the set whose deadline lies before {@code limit}. */
  List<MockExam> expired(Long setId, Instant limit);

  /**
   * Ids, ascending, of the sets after {@code afterSetId} with an open exam whose deadline lies
   * before {@code limit}.
   */
  List<Long> setsWithExpired(Instant limit, long afterSetId, int size);

  /** The newest first. */
  OffsetPage<MockExam> page(Long setId, int page, int size);

  void deleteOfSet(Long setId);
}
