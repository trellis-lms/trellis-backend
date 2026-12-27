package io.trellis.learningcontent.application.video.support;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.event.VideoPublicAvailabilityRequestedV1;
import io.trellis.learningcontent.api.event.VideoPublicSortRequestedV1;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.port.SortCandidateRecord;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Puts a ready transcript's video on the public list and asks for it to be sorted. A collaborator,
 * not a use case: it runs inside the transaction that stored the transcript, and the job that picks
 * up older videos emits the same event.
 */
@Service
@RequiredArgsConstructor
public class PublicVideoListing {
  private static final long MILLIS_PER_SECOND = 1_000;

  private final PublicVideoRepository publicVideos;
  private final VideoTranscriptRepository transcripts;
  private final OutboxWriter outboxWriter;

  public void transcriptReady(
      final RequestContext ctx, final VideoTranscript transcript, final Instant now) {
    final long captionedMs =
        transcript.segments().stream().mapToLong(TranscriptSegment::endMs).max().orElse(0);
    publicVideos.offerTranscript(
        transcript.videoSourceId(),
        transcript.id(),
        transcript.translateTo() != null,
        transcript.video() == null ? null : transcript.video().durationSeconds(),
        Math.toIntExact(captionedMs / MILLIS_PER_SECOND),
        automaticLanguage(transcript),
        now);
    publicVideos
        .claimSortRequest(transcript.videoSourceId(), now)
        .ifPresent(candidate -> requestSorting(ctx, candidate, now));
  }

  // A manual track can be a translation, so only automatic captions tell what is spoken.
  private static SpokenLanguage automaticLanguage(final VideoTranscript transcript) {
    return transcript.track().kind() == CaptionTrackKind.GENERATED
        ? SpokenLanguage.of(transcript.track().sourceLanguage()).orElse(null)
        : null;
  }

  public void requestSorting(
      final RequestContext ctx, final SortCandidateRecord candidate, final Instant now) {
    final VideoTranscript transcript =
        transcripts
            .findById(candidate.transcriptId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.TRANSCRIPT_VANISHED_MID_READ));
    final Sample sample = sample(transcript.segments());
    final VideoPublicSortRequestedV1 event =
        new VideoPublicSortRequestedV1(
            candidate.videoId(),
            transcript.language().value(),
            transcript.track().kind(),
            candidate.title(),
            candidate.channelName(),
            candidate.durationSeconds(),
            candidate.availabilityKnown(),
            sample.text(),
            sample.endMs(),
            now);
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                VideoPublicSortRequestedV1.EVENT_TYPE, AGGREGATE_TYPE, candidate.videoId(), event)
            .withVersion(VideoPublicSortRequestedV1.EVENT_VERSION));
  }

  /** Asks only whether a sorted video can still be shown; its groups are not asked again. */
  public void requestAvailability(
      final RequestContext ctx, final String videoId, final Instant now) {
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                VideoPublicAvailabilityRequestedV1.EVENT_TYPE,
                AGGREGATE_TYPE,
                videoId,
                new VideoPublicAvailabilityRequestedV1(videoId, now))
            .withVersion(VideoPublicAvailabilityRequestedV1.EVENT_VERSION));
  }

  /** The first lines of the captions, up to the sample limit. */
  private record Sample(String text, long endMs) {}

  private static Sample sample(final List<TranscriptSegment> segments) {
    final StringBuilder text = new StringBuilder();
    long endMs = 0;
    for (final TranscriptSegment segment : segments) {
      if (text.length() >= VideoPublicSortRequestedV1.MAX_SAMPLE) {
        break;
      }
      text.append(text.isEmpty() ? "" : " ").append(segment.text());
      endMs = segment.endMs();
    }
    int end = Math.min(text.length(), VideoPublicSortRequestedV1.MAX_SAMPLE);
    // Never cut a character outside the Basic Multilingual Plane in half.
    if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
      end--;
    }
    return new Sample(text.substring(0, end), endMs);
  }

  private static final String AGGREGATE_TYPE = "PublicVideo";
}
