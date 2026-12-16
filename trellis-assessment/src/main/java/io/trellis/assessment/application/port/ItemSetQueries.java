package io.trellis.assessment.application.port;

import io.trellis.assessment.application.view.ItemSetSummaryView;
import io.trellis.common.page.CursorPage;

/** Read-only queries over {@code item_set} that answer straight with views (ADR 0004). */
public interface ItemSetQueries {

  /** One keyset page of the item sets of one owner, newest first. */
  CursorPage<ItemSetSummaryView> pageOwnedBy(Long ownerId, String after, int limit);
}
