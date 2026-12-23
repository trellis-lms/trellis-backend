package io.trellis.assessment.infrastructure.persistence.questionset;

import io.trellis.assessment.application.questionset.port.QuestionSetQueries;
import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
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
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The keyset page of exam heads, then their latest revisions in one further query. */
@Repository
@RequiredArgsConstructor
class JpaQuestionSetQueries implements QuestionSetQueries {
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT s.* FROM question_set s WHERE TRUE";
  private static final String OWNED_BY = "s.owner_id = :ownerId";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;
  private final QuestionSetRevisionJpaRepository revisions;

  @Override
  public CursorPage<QuestionSetListItemView> pageOwnedBy(
      final Long ownerId, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT)
            .and(OWNED_BY)
            .bind("ownerId", ownerId)
            .seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), QuestionSetEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<QuestionSetEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((QuestionSetEntity) row);
    }
    final CursorPage<QuestionSetEntity> page =
        KEYSET.page(rows, limit, row -> List.of(row.getId()), cursors);

    final Map<Long, QuestionSetRevisionEntity> latest =
        revisions
            .findLatestOf(page.items().stream().map(QuestionSetEntity::getId).toArray(Long[]::new))
            .stream()
            .collect(
                Collectors.toMap(QuestionSetRevisionEntity::getQuestionSetId, Function.identity()));
    return page.map(head -> QuestionSetEntityMapper.toListItemView(head, latest.get(head.getId())));
  }
}
