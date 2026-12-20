package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.view.PracticeHistoryEntryView;
import io.trellis.learningcontent.web.rest.dto.practicing.PracticeHistoryPage;

public final class PracticeHistoryResponseMapper {
  private PracticeHistoryResponseMapper() {}

  public static PracticeHistoryPage toPracticeHistoryPage(
      final CursorPage<PracticeHistoryEntryView> page) {
    return new PracticeHistoryPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
