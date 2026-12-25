package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.application.selfstudy.port.PracticeSetQueries;
import io.trellis.assessment.application.selfstudy.view.PracticeSetHead;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.QuestionRecord;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPracticeSetQueries implements PracticeSetQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          SortKey.of("activity_at", KeyType.TIMESTAMP), SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT s.* FROM self_study_set s WHERE TRUE";
  private static final String OWNED_BY = "s.learner_id = :learnerId";
  private static final String MATCHES = "(s.title || ' ' || s.subject) ILIKE :search ESCAPE '\\'";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;
  private final SelfStudySetJpaRepository sets;
  private final SelfStudyRunJpaRepository runs;
  private final SelfStudyEntityMapper mapper;

  @Override
  public CursorPage<PracticeSetHead> page(
      final Long learnerId, final String search, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT).and(OWNED_BY).bind("learnerId", learnerId);
    if (search != null) {
      select.and(MATCHES).bind("search", containing(search));
    }
    select.seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), SelfStudySetEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<SelfStudySetEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((SelfStudySetEntity) row);
    }
    return KEYSET
        .page(rows, limit, row -> List.of(row.getActivityAt(), row.getId()), cursors)
        .map(this::toHead);
  }

  @Override
  public List<QuestionRecord> questionRecords(final Collection<Long> setIds) {
    if (setIds.isEmpty()) {
      return List.of();
    }
    return sets.questionRecords(List.copyOf(setIds)).stream()
        .map(
            row ->
                new QuestionRecord(
                    row.getSetId(),
                    row.getQuestionId(),
                    row.getLatestKnown(),
                    Math.toIntExact(row.getMisses())))
        .toList();
  }

  @Override
  public List<Integer> latestScores(final Long setId, final int limit) {
    return runs.latestScores(setId, limit);
  }

  @Override
  public Totals totals(final Long learnerId) {
    final SelfStudySetJpaRepository.TotalsRow row = sets.totals(learnerId);
    return new Totals(
        Math.toIntExact(row.getSets()),
        Math.toIntExact(row.getQuestions()),
        Math.toIntExact(sets.mastered(learnerId)));
  }

  private PracticeSetHead toHead(final SelfStudySetEntity entity) {
    return new PracticeSetHead(
        entity.getId(),
        entity.getTitle(),
        entity.getSubject(),
        mapper.questions(entity).stream().map(PracticeQuestion::id).toList(),
        entity.getUpdatedAt(),
        entity.getLastPractisedAt(),
        entity.getBestScore());
  }

  private static String containing(final String search) {
    return "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }
}
