package io.trellis.learningcontent.api.event;

import java.time.Instant;

/**
 * Payload of {@code video.transcript.readings.requested} v1. Must match {@code
 * contracts/events/video.transcript.readings.requested/v1.schema.json} field for field; change the
 * schema first, and make a breaking change a new version. It carries no text: the worker reads the
 * segments through {@code GET /api/video-transcripts/{transcriptId}} and answers through {@code PUT
 * /api/video-transcripts/{transcriptId}/readings/result}.
 *
 * @param transcriptId decimal Long id of the ready transcript
 * @param language the language of its captions
 */
public record VideoTranscriptReadingsRequestedV1(
    String transcriptId, String language, Instant requestedAt) {
  public static final String EVENT_TYPE = "video.transcript.readings.requested";
  public static final int EVENT_VERSION = 1;
}
