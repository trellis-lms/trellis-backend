package io.trellis.assessment.application.questionset.port;

import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QuestionSetRepository {
  Optional<QuestionSet> findById(Long id);

  boolean existsById(Long id);

  /** A head at revision 1: the caller adds that revision in the same transaction. */
  QuestionSet create(Long ownerId, Long bankId, Instant now);

  /** Writes only if the stored latest revision is {@code expectedRevision}. */
  void update(QuestionSet next, int expectedRevision);

  void addRevision(QuestionSetRevision revision, List<RevisionItem> items);

  Optional<QuestionSetRevision> findRevision(Long questionSetId, int number);

  /** Newest first. */
  List<QuestionSetRevision> findRevisions(Long questionSetId, int limit);

  /** In reading order. */
  List<RevisionItem> findItems(Long revisionId);
}
