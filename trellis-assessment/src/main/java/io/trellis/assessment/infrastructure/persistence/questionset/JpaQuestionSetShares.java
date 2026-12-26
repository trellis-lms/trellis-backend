package io.trellis.assessment.infrastructure.persistence.questionset;

import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.common.page.OffsetPage;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaQuestionSetShares implements QuestionSetShares {
  private final QuestionSetShareJpaRepository rows;

  @Override
  public boolean isShared(final Long questionSetId, final Long userId) {
    return rows.findByUser(questionSetId, userId).isPresent();
  }

  @Override
  public void add(final Long questionSetId, final Long userId, final Instant at) {
    rows.insertIfAbsent(questionSetId, userId, at);
  }

  @Override
  public Optional<Share> find(final Long questionSetId, final Long userId) {
    return rows.findByUser(questionSetId, userId).map(QuestionSetEntityMapper::toShare);
  }

  @Override
  public Optional<Share> findById(final Long questionSetId, final Long shareId) {
    return rows.findOfSet(questionSetId, shareId).map(QuestionSetEntityMapper::toShare);
  }

  @Override
  public List<Share> of(final Long questionSetId) {
    return rows.findOfSet(questionSetId).stream().map(QuestionSetEntityMapper::toShare).toList();
  }

  @Override
  public int count(final Long questionSetId) {
    return rows.countOfSet(questionSetId);
  }

  @Override
  public void remove(final Long shareId) {
    rows.deleteById(shareId);
  }

  @Override
  public OffsetPage<SharedExam> sharedWith(
      final Long userId,
      final String search,
      final String subject,
      final int page,
      final int size) {
    final String pattern = search == null ? null : containing(search);
    final List<SharedExam> items =
        rows.sharedWith(userId, pattern, subject, size, (long) page * size).stream()
            .map(QuestionSetEntityMapper::toSharedExam)
            .toList();
    return new OffsetPage<>(items, page, size, rows.countSharedWith(userId, pattern, subject));
  }

  @Override
  public List<String> subjectsSharedWith(final Long userId) {
    return rows.subjectsSharedWith(userId);
  }

  @Override
  public boolean sharesQuestion(final Long userId, final Collection<Long> questionRevisionIds) {
    return rows.sharesQuestion(userId, questionRevisionIds.toArray(Long[]::new));
  }

  private static String containing(final String search) {
    return "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }
}
