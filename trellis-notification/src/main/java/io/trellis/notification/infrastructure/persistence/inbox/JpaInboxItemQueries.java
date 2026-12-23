package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.application.inbox.port.InboxFilter;
import io.trellis.notification.application.inbox.port.InboxItemQueries;
import io.trellis.notification.application.inbox.view.InboxItemView;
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

@Repository
@RequiredArgsConstructor
class JpaInboxItemQueries implements InboxItemQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          SortKey.of("occurred_at", KeyType.TIMESTAMP), SortKey.of("id", KeyType.LONG));
  private static final String SELECT =
      "SELECT i.* FROM inbox_item i WHERE i.recipient_id = :recipientId";
  private static final String UNREAD = "i.read_at IS NULL";
  private static final String READ = "i.read_at IS NOT NULL";
  private static final String HAS_KIND = "i.kind = :kind";

  @PersistenceContext private EntityManager entityManager;

  private final InboxItemJpaRepository inboxItems;
  private final CursorCodec cursors;

  @Override
  public CursorPage<InboxItemView> page(
      final InboxFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = select(filter).seek(KEYSET, cursor, limit);

    return KEYSET.page(
        fetch(select), limit, item -> List.of(item.occurredAt(), item.id()), cursors);
  }

  @Override
  public int countUnread(final Long recipientId, final int atMost) {
    return inboxItems.countUnread(recipientId, atMost);
  }

  private static FilteredSelect select(final InboxFilter filter) {
    final FilteredSelect select =
        FilteredSelect.from(SELECT).bind("recipientId", filter.recipientId());
    if (filter.unread() != null) {
      select.and(filter.unread() ? UNREAD : READ);
    }
    return select.andIfPresent(HAS_KIND, "kind", filter.kind(), InboxItemKind::name);
  }

  private List<InboxItemView> fetch(final FilteredSelect select) {
    final Query query = entityManager.createNativeQuery(select.sql(), InboxItemEntity.class);
    select.parameters().forEach(query::setParameter);

    final List<InboxItemView> items = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      items.add(InboxItemEntityMapper.toInboxItemView((InboxItemEntity) row));
    }
    return items;
  }
}
