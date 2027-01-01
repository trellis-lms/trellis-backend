package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.application.video.view.VideoSortingView;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoGroups;
import io.trellis.learningcontent.domain.video.value.VideoSortOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Writes the public list's columns of {@code video_source}. Runs inside the caller's transaction.
 *
 * <p>A sort request is claimed by marking the row, so each video asks to be sorted once however
 * many callers try.
 */
public interface PublicVideoRepository {
  /**
   * Keeps the transcript as the one the list opens, unless the video has one already; a transcript
   * without a translation replaces one with.
   *
   * @param reportedDuration what the worker read about the video, or null
   * @param captionedDuration where the last caption ends, used while nothing was reported
   * @param automaticLanguage the language of automatic captions, which are in the spoken one, or
   *     null; kept only while the video has no spoken language
   */
  void offerTranscript(
      long videoSourceId,
      long transcriptId,
      boolean translated,
      Integer reportedDuration,
      int captionedDuration,
      SpokenLanguage automaticLanguage,
      Instant now);

  /** Empty when already claimed, or when the video is known not to be listable. */
  Optional<SortCandidateRecord> claimSortRequest(long videoSourceId, Instant now);

  List<SortCandidateRecord> claimPendingSortRequests(int limit, Instant now);

  /**
   * Claims the videos whose availability is due again: listed ones last asked before the first
   * instant, unlisted ones before the second. Nothing changes until the worker answers.
   *
   * @return the claimed video ids
   */
  List<String> claimAvailabilityRechecks(
      Instant listedBefore, Instant unlistedBefore, int limit, Instant now);

  /**
   * Writes the availability and nothing else; a null value keeps the stored one.
   *
   * @return false when no video with a stored transcript has this id
   */
  boolean recordAvailability(YoutubeVideoId videoId, VideoAvailability availability);

  /**
   * Has the availability asked again from that instant.
   *
   * @return false when no video with a stored transcript has this id
   */
  boolean deferAvailability(YoutubeVideoId videoId, Instant dueAt);

  /** False when no video with a stored transcript has this id. */
  boolean setVisibility(YoutubeVideoId videoId, boolean hidden, String reason, Instant now);

  /**
   * Replaces the groups; an availability value or spoken language that is null keeps the stored
   * one.
   *
   * @return false when no video with a stored transcript has this id
   */
  boolean recordGroups(
      YoutubeVideoId videoId,
      VideoGroups groups,
      VideoAvailability availability,
      SpokenLanguage spokenLanguage,
      VideoSortOutcome outcome,
      SortDetail detail,
      Instant now);

  boolean recordSortFailure(YoutubeVideoId videoId, SortDetail detail, Instant now);

  /**
   * Claims the video for another sort, unless a request younger than {@code staleBefore} is out.
   */
  Optional<SortCandidateRecord> claimResort(
      YoutubeVideoId videoId, Instant staleBefore, Instant now);

  /** An admin's choice; a null {@code topic} or {@code kind} leaves that one as it is. */
  boolean chooseGroups(YoutubeVideoId videoId, PublicVideoTopic topic, VideoKind kind);

  boolean isPublic(YoutubeVideoId videoId);

  /**
   * Videos that are not on record are left out; a request older than {@code staleBefore} is lost.
   */
  List<VideoSortingView> findSorting(Collection<YoutubeVideoId> videoIds, Instant staleBefore);
}
