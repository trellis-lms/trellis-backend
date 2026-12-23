package io.trellis.assessment.infrastructure.persistence.question;

import io.trellis.assessment.application.question.port.QuestionFilter;
import io.trellis.assessment.application.question.port.QuestionQueries;
import io.trellis.assessment.application.question.view.QuestionListItemView;
import io.trellis.assessment.infrastructure.persistence.questionset.QuestionSetRevisionItemJpaRepository;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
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
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The keyset page of question heads, then their current revisions in one further query. */
@Repository
@RequiredArgsConstructor
class JpaQuestionQueries implements QuestionQueries {
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT q.* FROM question q WHERE TRUE";
  private static final String OWNED_BY = "q.owner_id = :ownerId";
  private static final String IN_BANK = "q.bank_id = :bankId";
  private static final String CURRENT_REVISION =
      "EXISTS (SELECT 1 FROM question_revision r"
          + " WHERE r.question_id = q.id AND r.number = q.current_revision";
  private static final String PROMPT_LIKE = " AND r.prompt ILIKE :text ESCAPE '\\'";
  private static final String SUBJECT_LIKE = " AND r.subject ILIKE :subject ESCAPE '\\'";
  private static final String TOPIC_LIKE = " AND r.topic ILIKE :topic ESCAPE '\\'";
  private static final String OF_TYPE = " AND r.question_type = :type";
  private static final String OF_DIFFICULTY = " AND r.difficulty = :difficulty";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;
  private final QuestionRevisionJpaRepository revisions;
  private final QuestionEntityMapper mapper;
  private final QuestionSetRevisionItemJpaRepository examItems;

  @Override
  public CursorPage<QuestionListItemView> pageOwnedBy(
      final Long ownerId, final QuestionFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final CursorPage<QuestionEntity> page =
        KEYSET.page(
            heads(ownerId, filter, cursor, limit), limit, row -> List.of(row.getId()), cursors);

    final Long[] ids = page.items().stream().map(QuestionEntity::getId).toArray(Long[]::new);
    final Map<Long, QuestionRevisionEntity> current =
        revisions.findCurrentOf(ids).stream()
            .collect(Collectors.toMap(QuestionRevisionEntity::getQuestionId, Function.identity()));
    final Set<Long> used = examItems.findUsedAmong(ids);
    return page.map(
        head ->
            new QuestionListItemView(
                mapper.toQuestionView(head, current.get(head.getId())),
                used.contains(head.getId())));
  }

  private List<QuestionEntity> heads(
      final Long ownerId, final QuestionFilter filter, final Cursor cursor, final int limit) {
    final StringBuilder revision = new StringBuilder(CURRENT_REVISION);
    FilteredSelect select = FilteredSelect.from(SELECT).and(OWNED_BY).bind("ownerId", ownerId);
    if (filter.bankId() != null) {
      select = select.and(IN_BANK).bind("bankId", filter.bankId());
    }
    if (filter.text() != null) {
      revision.append(PROMPT_LIKE);
      select = select.bind("text", JdbcSupport.containsPattern(filter.text()));
    }
    if (filter.subject() != null) {
      revision.append(SUBJECT_LIKE);
      select = select.bind("subject", JdbcSupport.containsPattern(filter.subject()));
    }
    if (filter.topic() != null) {
      revision.append(TOPIC_LIKE);
      select = select.bind("topic", JdbcSupport.containsPattern(filter.topic()));
    }
    if (filter.type() != null) {
      revision.append(OF_TYPE);
      select = select.bind("type", filter.type().name());
    }
    if (filter.difficulty() != null) {
      revision.append(OF_DIFFICULTY);
      select = select.bind("difficulty", filter.difficulty().name());
    }
    select = select.and(revision.append(')').toString()).seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), QuestionEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<QuestionEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((QuestionEntity) row);
    }
    return rows;
  }
}
