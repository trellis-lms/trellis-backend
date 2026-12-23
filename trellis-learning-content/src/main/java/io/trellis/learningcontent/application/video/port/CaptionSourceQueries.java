package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.CursorPage;

public interface CaptionSourceQueries {
  /** Saves, newest first. */
  CursorPage<CaptionChangeRecord> changes(String after, int limit);
}
