package io.trellis.assessment.application.bank.port;

import io.trellis.assessment.domain.bank.model.QuestionBank;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface QuestionBankRepository {
  Optional<QuestionBank> findById(Long id);

  List<QuestionBank> findAllOwnedBy(Long ownerId);

  /** The teacher's default bank, or else their oldest one that is not archived. */
  Optional<QuestionBank> findFallback(Long ownerId);

  QuestionBank create(Long ownerId, String name, String subject, Instant now);

  /** Does nothing when the owner already has a default bank, even one still being committed. */
  void createDefaultIfAbsent(Long ownerId, String name, Instant now);

  /** Writes only if the stored version is the one before {@code next.version()}. */
  void update(QuestionBank next);

  Map<Long, Long> countQuestionsByBank(Long ownerId);
}
