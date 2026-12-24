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
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Removes pictures nobody needs: uploads never confirmed within the pending window, and ready
 * pictures no content has used within the unused window. A referenced picture is never removed. The
 * rows go first and the bytes only after they commit, so content never points at a row whose bytes
 * are gone.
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

  /** Returns how many pictures this batch looked at; a full batch means there may be more. */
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

    final List<String> objectKeys = new ArrayList<>();
    for (final StoredMedia media : candidates) {
      if (mediaStore.deleteIfUnreferenced(media.id())) {
        objectKeys.add(media.objectKey());
      }
    }
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            objectKeys.forEach(PurgeUnusedMediaUseCase.this::deleteObject);
          }
        });
    return candidates.size();
  }

  private void deleteObject(final String objectKey) {
    try {
      objectStorage.delete(objectKey);
    } catch (TrellisException storageDown) {
      // The row is gone, so nothing can show the picture; the orphaned bytes only cost space.
      log.atWarn()
          .setCause(storageDown)
          .addKeyValue("objectKey", objectKey)
          .log("Picture row purged but its object could not be deleted");
    }
  }
}
