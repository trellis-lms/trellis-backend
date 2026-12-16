package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.application.view.ItemSetSummaryView;
import io.trellis.assessment.web.rest.dto.reading.ItemSetPage;
import io.trellis.common.page.CursorPage;

public final class ItemSetResponseMapper {
  private ItemSetResponseMapper() {}

  public static ItemSetPage toItemSetPage(final CursorPage<ItemSetSummaryView> page) {
    return new ItemSetPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
