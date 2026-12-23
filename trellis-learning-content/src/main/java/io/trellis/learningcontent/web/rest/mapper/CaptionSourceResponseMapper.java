package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import io.trellis.learningcontent.web.rest.dto.captionsource.CaptionChangePage;

public final class CaptionSourceResponseMapper {
  private CaptionSourceResponseMapper() {}

  public static CaptionChangePage toCaptionChangePage(final CursorPage<CaptionChangeSetView> page) {
    return new CaptionChangePage(page.items(), page.nextCursor(), page.hasNext());
  }
}
