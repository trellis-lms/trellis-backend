package io.trellis.assessment.application.questionset.port;

import io.trellis.common.page.OffsetPage;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Who each exam is shared with. */
public interface QuestionSetShares {
  record Share(Long id, Long questionSetId, Long userId, Instant createdAt) {}

  /** A shared exam at its latest revision. */
  record SharedExam(
      Long questionSetId,
      Long ownerId,
      String title,
      String subject,
      int questionCount,
      BigDecimal totalPoints,
      Instant sharedAt,
      Instant updatedAt) {}

  boolean isShared(Long questionSetId, Long userId);

  /** Does nothing when the person already has the exam. */
  void add(Long questionSetId, Long userId, Instant at);

  Optional<Share> find(Long questionSetId, Long userId);

  Optional<Share> findById(Long questionSetId, Long shareId);

  /** Oldest first. */
  List<Share> of(Long questionSetId);

  int count(Long questionSetId);

  void remove(Long shareId);

  /**
   * The exams shared with the person, most recently shared first.
   *
   * @param search part of a title or subject, or null
   * @param subject the whole subject, or null
   */
  OffsetPage<SharedExam> sharedWith(Long userId, String search, String subject, int page, int size);

  /** The subjects of everything shared with the person, in alphabetical order. */
  List<String> subjectsSharedWith(Long userId);

  /** Whether one of these question revisions is in the latest revision of an exam shared so. */
  boolean sharesQuestion(Long userId, Collection<Long> questionRevisionIds);
}
