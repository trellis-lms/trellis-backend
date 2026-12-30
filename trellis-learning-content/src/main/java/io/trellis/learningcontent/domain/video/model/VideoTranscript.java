package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.error.ConflictException;
import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.error.VideoErrorCode;
import io.trellis.learningcontent.domain.video.value.CaptionTrack;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.VideoMetadata;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * The transcript of one video in one language, optionally with a translation. Shared by every
 * learner: the key is (video, language, translateTo), so a second request for the same key finds
 * this one instead of asking the worker again.
 *
 * <p>Immutable: each transition returns the next state with {@code version + 1}, and the repository
 * writes it only if the stored version is still the one that was read. {@code PENDING} leaves only
 * through {@link #complete} or {@link #fail}; a transient failure may return to {@code PENDING}
 * through {@link #retry}.
 *
 * @param videoSourceId row of the video this transcript belongs to
 * @param video null until the worker has reported it
 * @param track null until the transcript is ready
 * @param completedAt null while pending
 * @param captionSource which source answered; null while pending and for answers older than the
 *     sources
 * @param availableLanguages the languages the video does have, when the asked one is not among them
 * @param version starts at 1, increases by one per change
 * @param attempt which request of the worker this state belongs to: starts at 1 and increases only
 *     when the transcript is requested again, so a repeated answer still names the current attempt
 * @param sourcesChangedAt for a failure, when the caption sources the worker followed last changed;
 *     null when the worker did not say
 * @param fallbackTranscriptId the transcript of the video's own captions, when the asked language
 *     is not among them; null otherwise
 */
public record VideoTranscript(
    Long id,
    Long videoSourceId,
    YoutubeVideoId videoId,
    LanguageCode language,
    LanguageCode translateTo,
    TranscriptStatus status,
    TranscriptFailureCode failureCode,
    VideoMetadata video,
    CaptionTrack track,
    List<TranscriptSegment> segments,
    List<TranscriptSegment> translation,
    Instant requestedAt,
    Instant completedAt,
    long version,
    int attempt,
    CaptionSource captionSource,
    List<String> availableLanguages,
    Instant sourcesChangedAt,
    Long fallbackTranscriptId) {
  public static final String AGGREGATE_TYPE = "VideoTranscript";
  private static final long FIRST_VERSION = 1;

  /** Failures that say something about the upstream right now, not about the video. */
  private static final Set<TranscriptFailureCode> TRANSIENT_FAILURES =
      Set.of(
          TranscriptFailureCode.UPSTREAM_BLOCKED,
          TranscriptFailureCode.UPSTREAM_ERROR,
          TranscriptFailureCode.RATE_LIMITED,
          TranscriptFailureCode.TIMEOUT,
          TranscriptFailureCode.INCOMPLETE);

  /** Failures of the video itself, which no other source can get round. */
  private static final Set<TranscriptFailureCode> FINAL_FAILURES =
      Set.of(
          TranscriptFailureCode.VIDEO_UNAVAILABLE,
          TranscriptFailureCode.EMBED_DISABLED,
          TranscriptFailureCode.LOGIN_REQUIRED);

  public VideoTranscript {
    Checks.notNull(id, LearningContentMessages.Fields.ID);
    Checks.notNull(videoSourceId, LearningContentMessages.Fields.VIDEO_SOURCE_ID);
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notNull(language, LearningContentMessages.Fields.LANGUAGE);
    Checks.notNull(status, LearningContentMessages.Fields.STATUS);
    Checks.notNull(requestedAt, LearningContentMessages.Fields.REQUESTED_AT);
    segments = List.copyOf(segments);
    translation = List.copyOf(translation);
    availableLanguages = List.copyOf(availableLanguages);
  }

  public static Draft draft(
      final YoutubeVideoId videoId,
      final LanguageCode language,
      final LanguageCode translateTo,
      final Instant requestedAt) {
    return new Draft(videoId, language, translateTo, requestedAt);
  }

  /** A request that has no row yet; it becomes a {@code PENDING} transcript when saved. */
  public record Draft(
      YoutubeVideoId videoId,
      LanguageCode language,
      LanguageCode translateTo,
      Instant requestedAt) {
    public Draft {
      Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
      Checks.notNull(language, LearningContentMessages.Fields.LANGUAGE);
      Checks.notNull(requestedAt, LearningContentMessages.Fields.REQUESTED_AT);
    }

    public long version() {
      return FIRST_VERSION;
    }
  }

  public boolean isPending() {
    return status == TranscriptStatus.PENDING;
  }

  public boolean isFailed() {
    return status == TranscriptStatus.FAILED;
  }

  public boolean isReady() {
    return status == TranscriptStatus.READY;
  }

  /**
   * Whether {@code other} has exactly this transcript's timeline: as many segments, each with the
   * same start and end. A translation must, or its lines would not pair with the sentences.
   */
  public boolean hasTimelineOf(final List<TranscriptSegment> other) {
    if (other.size() != segments.size()) {
      return false;
    }
    for (int index = 0; index < segments.size(); index++) {
      final TranscriptSegment mine = segments.get(index);
      final TranscriptSegment theirs = other.get(index);
      if (mine.startMs() != theirs.startMs() || mine.endMs() != theirs.endMs()) {
        return false;
      }
    }
    return true;
  }

  /**
   * True for a transient failure that has been failed for at least {@code delay}: asking again may
   * now succeed, so the next request should queue a new attempt instead of replaying the failure.
   */
  public boolean canRetry(final Instant now, final Duration delay) {
    return status == TranscriptStatus.FAILED
        && TRANSIENT_FAILURES.contains(failureCode)
        && !completedAt.plus(delay).isAfter(now);
  }

  /**
   * True for a failure found without the last change of the caption sources or their keys: a source
   * that the last attempt did not know may answer now. The worker follows a policy for a while, so
   * what counts is the policy it followed, and only without that the time the failure landed.
   */
  public boolean failedBefore(final Instant changedAt) {
    if (status != TranscriptStatus.FAILED
        || FINAL_FAILURES.contains(failureCode)
        || fallbackTranscriptId != null) {
      return false;
    }
    final Instant followed = sourcesChangedAt == null ? completedAt : sourcesChangedAt;
    return followed.isBefore(changedAt);
  }

  /**
   * True for a pending transcript whose request is older than {@code timeout}: its event was lost
   * or dead-lettered without a result, so the next request should queue a fresh attempt.
   */
  public boolean isStalePending(final Instant now, final Duration timeout) {
    return isPending() && !requestedAt.plus(timeout).isAfter(now);
  }

  /**
   * Starts the next attempt from a retryable failure or a stale pending request. A late result that
   * names the earlier attempt no longer counts.
   */
  public VideoTranscript retry(final Instant now) {
    require(
        status == TranscriptStatus.FAILED || isPending(),
        "Only a failed or pending transcript can be requested again");
    return new VideoTranscript(
        id,
        videoSourceId,
        videoId,
        language,
        translateTo,
        TranscriptStatus.PENDING,
        null,
        video,
        null,
        List.of(),
        List.of(),
        now,
        null,
        version + 1,
        attempt + 1,
        null,
        List.of(),
        null,
        null);
  }

  public VideoTranscript complete(
      final VideoMetadata reportedVideo,
      final CaptionTrack reportedTrack,
      final List<TranscriptSegment> reportedSegments,
      final List<TranscriptSegment> reportedTranslation,
      final CaptionSource source,
      final Instant now) {
    require(isPending(), "Only a pending transcript can be completed");
    return supply(reportedVideo, reportedTrack, reportedSegments, reportedTranslation, source, now);
  }

  /**
   * Fills a transcript that has no captions yet with captions of its language, whether it was asked
   * for and is still pending or failed earlier. The worker may bring them while answering a request
   * for another language of the same video.
   */
  public VideoTranscript supply(
      final VideoMetadata reportedVideo,
      final CaptionTrack reportedTrack,
      final List<TranscriptSegment> reportedSegments,
      final List<TranscriptSegment> reportedTranslation,
      final CaptionSource source,
      final Instant now) {
    require(!isReady(), "A ready transcript is not filled again");
    // READY with an empty translation is valid: YouTube offers few translation targets and
    // rate-limits
    // that endpoint long before plain caption fetches, so the worker reports the source captions
    // and
    // leaves the translation empty (trellis-ai docs/evidence/TL-7-transcript-spike.md on branch
    // feat/TL-7-video-transcript-worker). Rejecting it would leave the transcript PENDING forever.
    return new VideoTranscript(
        id,
        videoSourceId,
        videoId,
        language,
        translateTo,
        TranscriptStatus.READY,
        null,
        reportedVideo,
        reportedTrack,
        reportedSegments,
        reportedTranslation,
        requestedAt,
        now,
        version + 1,
        attempt,
        source,
        List.of(),
        null,
        null);
  }

  public VideoTranscript fail(
      final TranscriptFailureCode code,
      final VideoMetadata reportedVideo,
      final List<String> reportedLanguages,
      final CaptionSource source,
      final Instant followedSourcesChangedAt,
      final Instant now) {
    require(isPending(), "Only a pending transcript can fail");
    Checks.notNull(code, LearningContentMessages.Fields.CODE);
    return new VideoTranscript(
        id,
        videoSourceId,
        videoId,
        language,
        translateTo,
        TranscriptStatus.FAILED,
        code,
        reportedVideo == null ? video : reportedVideo,
        null,
        List.of(),
        List.of(),
        requestedAt,
        now,
        version + 1,
        attempt,
        source,
        reportedLanguages,
        followedSourcesChangedAt,
        null);
  }

  /**
   * Ends a request whose language the video has no captions in, naming the transcript of the
   * captions it does have.
   */
  public VideoTranscript fallBackTo(
      final VideoTranscript captions,
      final VideoMetadata reportedVideo,
      final CaptionSource source,
      final Instant now) {
    require(isPending(), "Only a pending transcript can fail");
    return new VideoTranscript(
        id,
        videoSourceId,
        videoId,
        language,
        translateTo,
        TranscriptStatus.FAILED,
        TranscriptFailureCode.LANGUAGE_UNAVAILABLE,
        reportedVideo == null ? video : reportedVideo,
        null,
        List.of(),
        List.of(),
        requestedAt,
        now,
        version + 1,
        attempt,
        source,
        List.of(captions.track().sourceLanguage()),
        null,
        captions.id());
  }

  private static void require(final boolean allowed, final String message) {
    if (!allowed) {
      throw new ConflictException(VideoErrorCode.VIDEO_TRANSCRIPT_INVALID_TRANSITION, message);
    }
  }
}
