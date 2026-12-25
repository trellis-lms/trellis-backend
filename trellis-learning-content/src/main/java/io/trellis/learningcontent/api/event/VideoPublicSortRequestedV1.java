package io.trellis.learningcontent.api.event;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import java.time.Instant;

/**
 * Payload of {@code video.public.sort-requested} v1. Must match {@code
 * contracts/events/video.public.sort-requested/v1.schema.json} field for field; change the schema
 * first, and make a breaking change a new version.
 *
 * @param language the language the stored transcript was asked in
 * @param availabilityKnown false while the video is not listed because nobody has reported whether
 *     it is public, embeddable and free of an age limit
 * @param textSample the start of the captions, at most {@link #MAX_SAMPLE} characters
 * @param sampleEndMs where the last caption line in the sample ends, so the worker can tell how
 *     fast the video speaks
 */
public record VideoPublicSortRequestedV1(
    String videoId,
    String language,
    CaptionTrackKind captionKind,
    String title,
    String channelName,
    Integer durationSeconds,
    boolean availabilityKnown,
    String textSample,
    long sampleEndMs,
    Instant requestedAt) {
  public static final String EVENT_TYPE = "video.public.sort-requested";
  public static final int EVENT_VERSION = 1;
  public static final int MAX_SAMPLE = 6_000;
}
