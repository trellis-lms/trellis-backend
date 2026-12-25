package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.value.ImportedLibraryVideo;
import io.trellis.learningcontent.domain.video.value.LibraryVideoDetails;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Port to {@code video_library_entry}. Runs inside the caller's transaction. */
public interface VideoLibraryRepository {

  /**
   * Adds the video to the learner's library or, if it is there, refreshes its metadata and moves it
   * to the front of the recent list. The resume position of an existing entry is kept.
   */
  void open(Long learnerId, LibraryVideoDetails details, Instant now);

  /** Saves the resume position, last write wins; empty when the video is not in the library. */
  Optional<SavedPosition> recordPosition(
      Long learnerId, YoutubeVideoId videoId, long positionMs, Instant now);

  /** Removes the entry; false when it was not there. The video's notes stay. */
  boolean remove(Long learnerId, YoutubeVideoId videoId);

  /**
   * Adds the videos the library lacks and moves forward those it already holds with an older {@code
   * lastOpenedAt}; never moves one back. Returns how many rows changed, so a repeat is 0.
   */
  int importVideos(Long learnerId, List<ImportedLibraryVideo> videos, Instant now);
}
