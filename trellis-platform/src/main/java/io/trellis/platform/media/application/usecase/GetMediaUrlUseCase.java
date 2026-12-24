package io.trellis.platform.media.application.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaAccessPolicy;
import io.trellis.platform.media.api.MediaPermissions;
import io.trellis.platform.media.api.MediaReference;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.application.support.MediaCallers;
import io.trellis.platform.media.application.support.MediaMapper;
import io.trellis.platform.media.application.view.MediaUrlView;
import io.trellis.platform.media.error.MediaErrors;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A short-lived link to a ready picture, for its owner or for whoever a module's policy lets in.
 * Anyone else gets the same 404 as for an unknown id.
 */
@Service
@RequiredArgsConstructor
public class GetMediaUrlUseCase {

  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final List<MediaAccessPolicy> policies;
  private final MediaProperties properties;

  @RequiresPermission(anyOf = MediaPermissions.READ)
  @Transactional(readOnly = true)
  @Observed(name = "media.url")
  public MediaUrlView execute(final RequestContext ctx, final String id) {
    final StoredMedia media =
        MediaCallers.parseId(id)
            .flatMap(mediaStore::findById)
            .filter(found -> found.status() == MediaStatus.READY)
            .filter(found -> canRead(ctx, found))
            .orElseThrow(() -> MediaErrors.notFound(id));

    return MediaMapper.toUrlView(
        media, objectStorage.presignGet(media.objectKey(), properties.urlTtl()));
  }

  private boolean canRead(final RequestContext ctx, final StoredMedia media) {
    if (ActorIds.userIdOf(ctx.actor()).filter(media.ownerId()::equals).isPresent()) {
      return true;
    }
    if (policies.isEmpty()) {
      return false;
    }
    final List<MediaReference> references = mediaStore.referencesOf(media.id());
    return !references.isEmpty()
        && policies.stream().anyMatch(policy -> policy.canRead(ctx, references));
  }
}
