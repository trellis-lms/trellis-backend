package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonTotalsView;

public interface VideoLessonQueries {
  /** One keyset page of one teacher's lessons. */
  CursorPage<VideoLessonCardView> page(long ownerId, VideoLessonFilter filter);

  VideoLessonTotalsView totals(long ownerId);
}
