package io.trellis.assessment.application.question.port;

import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface QuestionRepository {
  Optional<Question> findById(Long id);

  /** The questions that exist among the ids, by id. */
  Map<Long, Question> findByIds(List<Long> ids);

  /** The revisions that exist among the revision ids, by revision id. */
  Map<Long, QuestionRevision> findRevisionsByIds(List<Long> revisionIds);

  /** A head with no revision yet: the caller adds revision 1 in the same transaction. */
  Question create(Long ownerId, Long bankId, Instant now);

  /** Writes only if the stored current revision is {@code expectedRevision}. */
  void update(Question next, int expectedRevision);

  QuestionRevision addRevision(Long questionId, int number, QuestionBody body, Instant now);

  Optional<QuestionRevision> findRevision(Long questionId, int number);

  /** The newest revisions of a question first, at most {@code limit}. */
  List<QuestionRevision> findRevisions(Long questionId, int limit);
}
