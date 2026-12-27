package io.trellis.platform.media.application.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Removes pictures nobody needs: uploads never confirmed within the pending window, and ready
 * pictures no content has used within the unused window. A referenced picture is never removed. The
 * bytes go first, under a lock on the unreferenced row, so a storage failure keeps the row and the
 * next run tries again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurgeUnusedMediaUseCase {
  static final String LOCK_KEY = "'media-purge'";

  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final MediaProperties properties;
  private final Clock clock;

  /** Returns how many pictures this batch removed; a full batch means there may be more. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT10M")
  @Transactional
  @Observed(name = "media.purge")
  public int execute(final RequestContext ctx) {
    final Instant now = clock.instant();
    final List<StoredMedia> candidates =
        mediaStore.findPurgeable(
            now.minus(properties.pendingAfter()),
            now.minus(properties.unusedAfter()),
            properties.purgeBatchSize());

    int removed = 0;
    int failed = 0;
    for (final StoredMedia media : candidates) {
      if (!mediaStore.lockIfUnreferenced(media.id())) {
        continue;
      }
      if (!deleteObject(media.objectKey())) {
        failed++;
      } else if (mediaStore.deleteIfUnreferenced(media.id())) {
        removed++;
      }
    }
    if (!candidates.isEmpty()) {
      log.atInfo()
          .addKeyValue("candidates", candidates.size())
          .addKeyValue("removed", removed)
          .addKeyValue("failed", failed)
          .log("Unused pictures cleaned up");
    }
    return removed;
  }

  private boolean deleteObject(final String objectKey) {
    try {
      objectStorage.delete(objectKey);
      return true;
    } catch (TrellisException storageDown) {
      log.atWarn()
          .setCause(storageDown)
          .addKeyValue("objectKey", objectKey)
          .log("Picture object could not be deleted; its row stays for the next run");
      return false;
    }
  }
}
