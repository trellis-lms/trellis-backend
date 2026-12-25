package io.trellis.learningcontent.application.video.port;

import java.time.Instant;

/**
 * A saved position beside the one it replaced.
 *
 * @param previousSave when the entry was last written
 * @param positionMs as stored, so clamped to the video's length
 */
public record SavedPosition(long previousPositionMs, Instant previousSave, long positionMs) {}
