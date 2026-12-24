package io.trellis.platform.media.application.model;

import java.time.Instant;

/**
 * One stored picture. While PENDING, the type and size are what the uploader declared; once READY,
 * the type is the one read from the bytes. Width and height are null when the header did not say.
 */
public record StoredMedia(
    Long id,
    Long ownerId,
    String objectKey,
    MediaStatus status,
    String contentType,
    long sizeBytes,
    Integer width,
    Integer height,
    Instant createdAt) {}
