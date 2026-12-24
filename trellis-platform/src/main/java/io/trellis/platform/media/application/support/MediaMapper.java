package io.trellis.platform.media.application.support;

import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.application.view.MediaUploadView;
import io.trellis.platform.media.application.view.MediaUrlView;
import io.trellis.platform.media.application.view.MediaView;

/** Views of stored pictures. */
public final class MediaMapper {
  private MediaMapper() {}

  public static MediaView toMediaView(final StoredMedia media) {
    return new MediaView(
        media.id().toString(),
        media.contentType(),
        media.sizeBytes(),
        media.width(),
        media.height());
  }

  public static MediaUploadView toUploadView(
      final StoredMedia media, final ObjectStorage.PresignedRequest upload) {
    return new MediaUploadView(
        media.id().toString(), upload.url().toString(), upload.headers(), upload.expiresAt());
  }

  public static MediaUrlView toUrlView(
      final StoredMedia media, final ObjectStorage.PresignedRequest read) {
    return new MediaUrlView(read.url().toString(), read.expiresAt(), media.width(), media.height());
  }
}
