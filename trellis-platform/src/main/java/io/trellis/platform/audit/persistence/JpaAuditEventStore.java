package io.trellis.platform.audit.persistence;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventRecord;
import io.trellis.platform.audit.AuditEventStore;
import io.trellis.platform.audit.SecurityOnlyAuditActions;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.sql.Timestamp;
import java.util.List;
import lombok.RequiredArgsConstructor;

/** Keyset search over the audit trail; filters are applied before paging. */
@RequiredArgsConstructor
public final class JpaAuditEventStore implements AuditEventStore {
  private static final String PAGE_SELECT =
      """
            SELECT id, occurred_at, actor_type, actor_id, action,
                   aggregate_type, aggregate_id, correlation_id, trace_id
              FROM audit_event
             WHERE TRUE
            """;
  private static final String AGGREGATE_TYPE_IS = "aggregate_type = :aggregateType";
  private static final String AGGREGATE_ID_IS = "aggregate_id = :aggregateId";
  private static final String ACTOR_ID_IS = "actor_id = :actorId";
  private static final String ACTION_IS = "action = :action";
  private static final String ACTION_IS_LISTED = "action NOT IN (:securityOnly)";
  private static final String CORRELATION_ID_IS = "correlation_id = :correlationId";
  private static final String OCCURRED_FROM = "occurred_at >= :occurredFrom";
  private static final String OCCURRED_TO = "occurred_at < :occurredTo";
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));

  @PersistenceContext private EntityManager entities;
  private final CursorCodec cursors;
  private final List<SecurityOnlyAuditActions> securityOnly;

  @Override
  public CursorPage<AuditEventRecord> page(
      final AuditEventFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = listed(select(filter)).seek(KEYSET, cursor, limit);
    final Query query = entities.createNativeQuery(select.sql(), AuditEventEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<?> result = query.getResultList();
    final List<AuditEventRecord> rows =
        result.stream().map(AuditEventEntity.class::cast).map(AuditEventEntity::toRecord).toList();
    return KEYSET.page(rows, limit, event -> List.of(event.id()), cursors);
  }

  private FilteredSelect listed(final FilteredSelect select) {
    final List<String> hidden =
        securityOnly.stream().flatMap(source -> source.actions().stream()).toList();
    return hidden.isEmpty() ? select : select.and(ACTION_IS_LISTED).bind("securityOnly", hidden);
  }

  private static FilteredSelect select(final AuditEventFilter filter) {
    return FilteredSelect.from(PAGE_SELECT)
        .andIfPresent(AGGREGATE_TYPE_IS, "aggregateType", filter.aggregateType())
        .andIfPresent(AGGREGATE_ID_IS, "aggregateId", filter.aggregateId())
        .andIfPresent(ACTOR_ID_IS, "actorId", filter.actorId())
        .andIfPresent(ACTION_IS, "action", filter.action())
        .andIfPresent(CORRELATION_ID_IS, "correlationId", filter.correlationId())
        .andIfPresent(OCCURRED_FROM, "occurredFrom", filter.occurredFrom(), Timestamp::from)
        .andIfPresent(OCCURRED_TO, "occurredTo", filter.occurredTo(), Timestamp::from);
  }
}
