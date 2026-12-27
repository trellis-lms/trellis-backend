package io.trellis.learningcontent.web.rest.dto.recording;

import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.api.dto.VideoPrivacy;
import io.trellis.learningcontent.application.video.usecase.recording.RecordTranscriptResultCommand;
import io.trellis.learningcontent.domain.video.value.CaptionTrack;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoMetadata;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.List;

/**
 * Body of the worker's result. Bean Validation checks shape only; which fields an outcome needs,
 * and every size limit, belong to {@code RecordTranscriptResultValidator}.
 *
 * @param attempt the {@code attempt} of the request event being answered; an answer to an earlier
 *     request is refused
 * @param sourcesChangedAt the {@code changedAt} of the caption policy the worker followed; optional
 */
public record RecordTranscriptResultRequest(
    @NotNull TranscriptOutcome outcome,
    TranscriptFailureCode failureCode,
    @Valid VideoInfoRequest video,
    @Valid TrackRequest track,
    List<@Valid @NotNull SegmentRequest> segments,
    List<@Valid @NotNull SegmentRequest> translation,
    CaptionSource source,
    List<@NotNull String> availableLanguages,
    @NotNull @Positive Integer attempt,
    Instant sourcesChangedAt) {

  public RecordTranscriptResultCommand toCommand() {
    return new RecordTranscriptResultCommand(
        outcome,
        failureCode,
        video == null ? null : video.toMetadata(),
        track == null ? null : track.toTrack(),
        segments(segments),
        segments(translation),
        source,
        availableLanguages,
        attempt,
        sourcesChangedAt);
  }

  private static List<TranscriptSegment> segments(final List<SegmentRequest> source) {
    return source == null
        ? List.of()
        : source.stream()
            .map(s -> new TranscriptSegment(s.startMs(), s.endMs(), s.text()))
            .toList();
  }

  /**
   * @param durationSeconds optional, like the three after it; the video is publicly listed only
   *     once it is reported public, embeddable and not age restricted
   */
  public record VideoInfoRequest(
      String title,
      String channelName,
      Integer durationSeconds,
      VideoPrivacy privacy,
      Boolean embeddable,
      Boolean ageRestricted) {
    VideoMetadata toMetadata() {
      return new VideoMetadata(
          title,
          channelName,
          durationSeconds,
          new VideoAvailability(privacy, embeddable, ageRestricted));
    }
  }

  /**
   * @param kindKnown false when the worker cannot tell whether {@code kind} is right; optional,
   *     absent means known
   */
  public record TrackRequest(
      @NotNull CaptionTrackKind kind, @NotNull String sourceLanguage, Boolean kindKnown) {
    CaptionTrack toTrack() {
      return new CaptionTrack(kind, sourceLanguage, kindKnown == null || kindKnown);
    }
  }

  public record SegmentRequest(@NotNull Long startMs, @NotNull Long endMs, @NotNull String text) {}
}
