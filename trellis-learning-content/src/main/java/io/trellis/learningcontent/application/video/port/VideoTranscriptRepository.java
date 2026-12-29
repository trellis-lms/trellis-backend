package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.Optional;

/**
 * Port to {@code video_transcript} and the {@code video_source} row it points at. Implementations
 * run inside the caller's transaction and never open one.
 */
public interface VideoTranscriptRepository {
  Optional<VideoTranscript> findById(long id);

  /** The video's own title, empty until a lookup has reported one. */
  Optional<String> titleOf(YoutubeVideoId videoId);

  Optional<VideoTranscript> findByRequest(
      YoutubeVideoId videoId, LanguageCode language, LanguageCode translateTo);

  /** When the longest waiting pending transcript requested after {@code after} was requested. */
  Optional<Instant> oldestPendingRequestedAfter(Instant after);

  /**
   * Saves a {@code PENDING} transcript for the draft's key unless one already exists. The unique
   * key decides, so of any number of concurrent first requests exactly one gets the saved row back
   * and the rest get empty.
   */
  Optional<VideoTranscript> createIfAbsent(VideoTranscript.Draft draft);

  /**
   * Writes {@code next} (and the video metadata it carries) if the stored row still has {@code
   * next.version() - 1}.
   *
   * @return false when another writer changed the row first; nothing was written
   */
  boolean updateIfVersionMatches(VideoTranscript next);
}
