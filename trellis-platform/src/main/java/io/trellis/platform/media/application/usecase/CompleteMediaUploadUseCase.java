package io.trellis.platform.media.application.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaPermissions;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.ImageInfo;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.application.support.ImageProbe;
import io.trellis.platform.media.application.support.MediaCallers;
import io.trellis.platform.media.application.support.MediaMapper;
import io.trellis.platform.media.application.view.MediaView;
import io.trellis.platform.media.error.MediaErrors;
import io.trellis.platform.media.error.MediaRejectedException;
import java.util.Optional;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confirms an upload once the bytes are in storage: the stored size and the type read from the
 * first bytes decide. A file that fails is removed with its row, so a retry starts over. Confirming
 * a ready picture again answers the same view.
 */
@Service
@RequiredArgsConstructor
public class CompleteMediaUploadUseCase {

  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final MediaProperties properties;

  @RequiresPermission(anyOf = MediaPermissions.UPLOAD)
  @Transactional(noRollbackFor = MediaRejectedException.class)
  @Observed(name = "media.upload-complete")
  public MediaView execute(final RequestContext ctx, final String id) {
    final Long ownerId = MediaCallers.ownerId(ctx);
    final StoredMedia media =
        MediaCallers.parseId(id)
            .flatMap(mediaStore::findById)
            .filter(found -> found.ownerId().equals(ownerId))
            .orElseThrow(() -> MediaErrors.notFound(id));
    if (media.status() == MediaStatus.READY) {
      return MediaMapper.toMediaView(media);
    }

    final OptionalLong stored = objectStorage.sizeOf(media.objectKey());
    if (stored.isEmpty()) {
      throw MediaErrors.uploadIncomplete(id);
    }
    final long maxBytes = properties.maxSize().toBytes();
    if (stored.getAsLong() > maxBytes) {
      throw reject(media, MediaErrors.rejectedTooLarge(maxBytes));
    }
    final Optional<ImageInfo> image =
        ImageProbe.probe(objectStorage.readStart(media.objectKey(), ImageProbe.HEADER_BYTES));
    if (image.isEmpty()) {
      throw reject(media, MediaErrors.rejectedType());
    }

    mediaStore.markReady(media.id(), image.get(), stored.getAsLong());
    return MediaMapper.toMediaView(mediaStore.findById(media.id()).orElseThrow());
  }

  private MediaRejectedException reject(
      final StoredMedia media, final MediaRejectedException reason) {
    objectStorage.delete(media.objectKey());
    mediaStore.delete(media.id());
    return reason;
  }
}
