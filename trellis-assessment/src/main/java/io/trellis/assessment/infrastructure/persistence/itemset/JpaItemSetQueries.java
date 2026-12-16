package io.trellis.assessment.infrastructure.persistence.itemset;

import io.trellis.assessment.application.port.ItemSetQueries;
import io.trellis.assessment.application.view.ItemSetSummaryView;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the item set read port: the keyset page of {@link ItemSetKeysetQuery}, run as a native
 * query that still returns entities (ADR 0004).
 */
@Repository
@RequiredArgsConstructor
class JpaItemSetQueries implements ItemSetQueries {
  // The newest id is the newest set; (owner_id, id DESC) is the index that serves this order.
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public CursorPage<ItemSetSummaryView> pageOwnedBy(
      final Long ownerId, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = ItemSetKeysetQuery.ownedBy(ownerId).seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), ItemSetEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<ItemSetEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((ItemSetEntity) row);
    }

    return KEYSET
        .page(rows, limit, row -> List.of(row.getId()), cursors)
        .map(ItemSetEntityMapper::toSummaryView);
  }
}
