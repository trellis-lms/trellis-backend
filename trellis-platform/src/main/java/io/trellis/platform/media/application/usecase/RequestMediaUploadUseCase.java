package io.trellis.platform.media.application.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.UuidV7;
import io.trellis.platform.media.api.MediaPermissions;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.application.support.MediaCallers;
import io.trellis.platform.media.application.support.MediaMapper;
import io.trellis.platform.media.application.support.MediaTypes;
import io.trellis.platform.media.application.view.MediaUploadView;
import io.trellis.platform.media.error.MediaErrors;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts an upload: a PENDING row and a presigned PUT whose signature covers the declared type and
 * size. The bytes go from the browser to storage; the app never holds them.
 */
@Service
@RequiredArgsConstructor
public class RequestMediaUploadUseCase {

  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final MediaProperties properties;
  private final Clock clock;

  @RequiresPermission(anyOf = MediaPermissions.UPLOAD)
  @Transactional
  @Observed(name = "media.upload-request")
  public MediaUploadView execute(
      final RequestContext ctx, final String contentType, final long sizeBytes) {
    if (!MediaTypes.ACCEPTED.contains(contentType)) {
      throw MediaErrors.typeNotAllowed();
    }
    final long maxBytes = properties.maxSize().toBytes();
    if (sizeBytes > maxBytes) {
      throw MediaErrors.tooLarge(maxBytes);
    }

    final Long ownerId = MediaCallers.ownerId(ctx);
    final String objectKey = MediaTypes.KEY_PREFIX + ownerId + "/" + UuidV7.next(clock);
    final StoredMedia pending =
        mediaStore.createPending(ownerId, objectKey, contentType, sizeBytes, clock.instant());
    return MediaMapper.toUploadView(
        pending,
        objectStorage.presignPut(objectKey, contentType, sizeBytes, properties.uploadTtl()));
  }
}
