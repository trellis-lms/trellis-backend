package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.util.Optional;

/** Read-only queries over the library and notes that answer straight with views (ADR 0004). */
public interface VideoLibraryQueries {

  Optional<LibraryVideoView> find(Long learnerId, YoutubeVideoId videoId);

  /** One keyset page of the learner's library, most recently opened first. */
  CursorPage<LibraryVideoView> pageRecent(Long learnerId, String after, int limit);

  /** One keyset page of the learner's notes on a video, in timeline order. */
  CursorPage<VideoNoteView> pageNotes(
      Long learnerId, YoutubeVideoId videoId, String after, int limit);
}
