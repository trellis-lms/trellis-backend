package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import io.trellis.learningcontent.web.rest.dto.videolesson.VideoLessonPage;

public final class VideoLessonResponseMapper {
  private VideoLessonResponseMapper() {}

  public static VideoLessonPage toVideoLessonPage(final CursorPage<VideoLessonCardView> page) {
    return new VideoLessonPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
