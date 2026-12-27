package io.trellis.learningcontent.api.event;

import java.time.Instant;

/**
 * Payload of {@code video.public.availability-requested} v1. Must match {@code
 * contracts/events/video.public.availability-requested/v1.schema.json} field for field; change the
 * schema first, and make a breaking change a new version.
 */
public record VideoPublicAvailabilityRequestedV1(String videoId, Instant requestedAt) {
  public static final String EVENT_TYPE = "video.public.availability-requested";
  public static final int EVENT_VERSION = 1;
}
