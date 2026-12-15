package io.trellis.platform.security.audit.persistence;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import io.trellis.platform.security.audit.SecurityEventFilter;
import io.trellis.platform.security.audit.SecurityEventRecord;
import io.trellis.platform.security.audit.SecurityEventStore;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.sql.Timestamp;
import java.util.List;

/** Keyset search over security events, newest first; filters are applied before paging. */
public final class JpaSecurityEventStore implements SecurityEventStore {
  private static final String PAGE_SELECT =
      """
            SELECT id, occurred_at, actor_type, actor_id, action,
                   outcome, error_code, correlation_id
              FROM security_event
             WHERE TRUE
            """;
  private static final String ACTOR_ID_IS = "actor_id = :actorId";
  private static final String ACTION_IS = "action = :action";
  private static final String OUTCOME_IS = "outcome = :outcome";
  private static final String ERROR_CODE_IS = "error_code = :errorCode";
  private static final String CORRELATION_ID_IS = "correlation_id = :correlationId";
  private static final String OCCURRED_FROM = "occurred_at >= :occurredFrom";
  private static final String OCCURRED_TO = "occurred_at < :occurredTo";
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));

  @PersistenceContext private EntityManager entities;
  private final CursorCodec cursors;

  public JpaSecurityEventStore(final CursorCodec cursors) {
    this.cursors = cursors;
  }

  @Override
  public CursorPage<SecurityEventRecord> page(
      final SecurityEventFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = select(filter).seek(KEYSET, cursor, limit);
    final Query query = entities.createNativeQuery(select.sql(), SecurityEventEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<?> result = query.getResultList();
    final List<SecurityEventRecord> rows =
        result.stream()
            .map(SecurityEventEntity.class::cast)
            .map(SecurityEventEntityMapper::toSecurityEventRecord)
            .toList();
    return KEYSET.page(rows, limit, event -> List.of(event.id()), cursors);
  }

  private static FilteredSelect select(final SecurityEventFilter filter) {
    return FilteredSelect.from(PAGE_SELECT)
        .andIfPresent(ACTOR_ID_IS, "actorId", filter.actorId())
        .andIfPresent(ACTION_IS, "action", filter.action())
        .andIfPresent(OUTCOME_IS, "outcome", filter.outcome())
        .andIfPresent(ERROR_CODE_IS, "errorCode", filter.errorCode())
        .andIfPresent(CORRELATION_ID_IS, "correlationId", filter.correlationId())
        .andIfPresent(OCCURRED_FROM, "occurredFrom", filter.occurredFrom(), Timestamp::from)
        .andIfPresent(OCCURRED_TO, "occurredTo", filter.occurredTo(), Timestamp::from);
  }
}
