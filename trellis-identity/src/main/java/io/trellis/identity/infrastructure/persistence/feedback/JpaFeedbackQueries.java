package io.trellis.identity.infrastructure.persistence.feedback;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.port.FeedbackFilter;
import io.trellis.identity.application.port.FeedbackQueries;
import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Feedback with its sender over native SQL, one statement per read (ADR 0004). */
@Repository
@RequiredArgsConstructor
class JpaFeedbackQueries implements FeedbackQueries {
  private static final String SELECT =
      """
      SELECT f.*, u.display_name AS sender_name, u.email AS sender_email
        FROM user_feedback f
        LEFT JOIN users u ON u.id = f.user_id
       WHERE TRUE
      """;
  private static final String KIND_IS = "f.kind = :kind";
  private static final String STATE_IS = "f.state = :state";
  private static final String TEXT_CONTAINS =
      "(f.message ILIKE :search ESCAPE '\\'"
          + " OR u.display_name ILIKE :search ESCAPE '\\'"
          + " OR u.email ILIKE :search ESCAPE '\\')";
  private static final String ID_IS = "f.id = :id";
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          SortKey.of("f.created_at", KeyType.TIMESTAMP), SortKey.of("f.id", KeyType.LONG));

  @PersistenceContext private EntityManager entities;
  private final CursorCodec cursors;

  @Override
  public CursorPage<AdminFeedback> page(
      final FeedbackFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT)
            .andIfPresent(KIND_IS, "kind", filter.kind(), FeedbackKind::name)
            .andIfPresent(STATE_IS, "state", filter.state(), FeedbackState::name)
            .andIfPresent(TEXT_CONTAINS, "search", filter.search(), JdbcSupport::containsPattern)
            .seek(KEYSET, cursor, limit);

    return KEYSET.page(fetch(select), limit, item -> List.of(item.createdAt(), item.id()), cursors);
  }

  @Override
  public Optional<AdminFeedback> find(final Long id) {
    return fetch(FilteredSelect.from(SELECT).and(ID_IS).bind("id", id)).stream().findFirst();
  }

  private List<AdminFeedback> fetch(final FilteredSelect select) {
    final Query query = entities.createNativeQuery(select.sql(), FeedbackEntity.WITH_SENDER);
    select.parameters().forEach(query::setParameter);

    final List<?> rows = query.getResultList();
    return rows.stream()
        .map(Object[].class::cast)
        .map(
            row ->
                FeedbackEntityMapper.toAdminFeedback(
                    (FeedbackEntity) row[0], (String) row[1], (String) row[2]))
        .toList();
  }
}
