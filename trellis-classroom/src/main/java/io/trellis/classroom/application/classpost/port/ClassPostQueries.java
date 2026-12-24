package io.trellis.classroom.application.classpost.port;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
import io.trellis.common.page.CursorPage;

/** Keyset pages of one class: pinned first (newest pin first), then newest first. */
public interface ClassPostQueries {
  /** Every post of the class, or only those in {@code state}. */
  CursorPage<ClassPostView> pageOf(Long classId, ClassPostState state, String after, int limit);

  CursorPage<PublishedPostRecord> publishedPageOf(Long classId, String after, int limit);
}
