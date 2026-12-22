package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;

/**
 * Reads a video id out of a path. An id that cannot be a YouTube id is simply not in the library,
 * the same answer as an unknown one.
 */
public final class LibraryVideoIds {
  private LibraryVideoIds() {}

  public static YoutubeVideoId require(final String raw) {
    if (!YoutubeVideoId.isValid(raw)) {
      throw VideoErrors.libraryEntryNotFound(raw);
    }
    return new YoutubeVideoId(raw);
  }
}
