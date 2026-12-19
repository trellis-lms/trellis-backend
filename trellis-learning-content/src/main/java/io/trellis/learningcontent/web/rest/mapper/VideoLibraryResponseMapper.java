package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.web.rest.dto.library.LibraryVideoPage;
import io.trellis.learningcontent.web.rest.dto.noting.VideoNotePage;

public final class VideoLibraryResponseMapper {
  private VideoLibraryResponseMapper() {}

  public static VideoNotePage toVideoNotePage(final CursorPage<VideoNoteView> page) {
    return new VideoNotePage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static LibraryVideoPage toLibraryVideoPage(final CursorPage<LibraryVideoView> page) {
    return new LibraryVideoPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
