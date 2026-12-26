package io.trellis.platform.media.application.support;

import io.trellis.common.id.UuidV7;
import io.trellis.platform.media.api.MediaCopies;
import io.trellis.platform.media.application.model.ImageInfo;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.error.MediaErrors;
import java.time.Clock;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Copies stored pictures to another owner: the bytes inside storage, a new row for each. */
@Service
@RequiredArgsConstructor
public class MediaCopier implements MediaCopies {

  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private final Clock clock;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Map<String, String> copy(final Long userId, final Collection<String> refs) {
    final Map<String, String> copies = new LinkedHashMap<>();
    for (final String ref : refs) {
      final StoredMedia source =
          MediaCallers.parseId(ref)
              .flatMap(mediaStore::findById)
              .filter(found -> found.status() == MediaStatus.READY)
              .orElseThrow(() -> MediaErrors.refNotFound(ref));
      final String key = MediaTypes.KEY_PREFIX + userId + "/" + UuidV7.next(clock);
      final StoredMedia made =
          mediaStore.createPending(
              userId, key, source.contentType(), source.sizeBytes(), clock.instant());
      // Registered first, so a copy that half succeeded is removed too.
      deleteOnRollback(key);
      objectStorage.copy(source.objectKey(), key);
      mediaStore.markReady(
          made.id(),
          new ImageInfo(source.contentType(), source.width(), source.height()),
          source.sizeBytes());
      copies.put(ref, String.valueOf(made.id()));
    }
    return copies;
  }

  /**
   * Storage takes no part in the transaction: a rollback removes the rows, this removes the object.
   * An unknown outcome keeps it, since the row may have been committed.
   */
  private void deleteOnRollback(final String key) {
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCompletion(final int status) {
            if (status == STATUS_ROLLED_BACK) {
              objectStorage.delete(key);
            }
          }
        });
  }
}
