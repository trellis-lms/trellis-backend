package io.trellis.platform.media.infrastructure.persistence;

import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReference;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import java.time.Instant;

/** Rows of the media tables to and from the application's records. */
final class MediaEntityMapper {
  private MediaEntityMapper() {}

  static StoredMedia toStoredMedia(final MediaEntity entity) {
    return new StoredMedia(
        entity.getId(),
        entity.getOwnerId(),
        entity.getObjectKey(),
        entity.getStatus(),
        entity.getContentType(),
        entity.getSizeBytes(),
        entity.getWidth(),
        entity.getHeight(),
        entity.getCreatedAt());
  }

  static MediaEntity toNewPending(
      final Long ownerId,
      final String objectKey,
      final String contentType,
      final long sizeBytes,
      final Instant now) {
    final MediaEntity entity = new MediaEntity();
    entity.setOwnerId(ownerId);
    entity.setObjectKey(objectKey);
    entity.setStatus(MediaStatus.PENDING);
    entity.setContentType(contentType);
    entity.setSizeBytes(sizeBytes);
    entity.setCreatedAt(now);
    return entity;
  }

  static MediaRefEntity toNewRef(
      final Long mediaId, final MediaOwner owner, final MediaField field) {
    final MediaRefEntity entity = new MediaRefEntity();
    entity.setMediaId(mediaId);
    entity.setOwnerModule(owner.module());
    entity.setOwnerType(owner.type());
    entity.setOwnerId(owner.id());
    entity.setField(field);
    return entity;
  }

  static MediaReference toReference(final MediaRefEntity entity) {
    return new MediaReference(
        new MediaOwner(entity.getOwnerModule(), entity.getOwnerType(), entity.getOwnerId()),
        entity.getField());
  }
}
