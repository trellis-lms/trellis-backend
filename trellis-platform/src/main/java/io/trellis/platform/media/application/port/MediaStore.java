package io.trellis.platform.media.application.port;

import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReference;
import io.trellis.platform.media.application.model.ImageInfo;
import io.trellis.platform.media.application.model.StoredMedia;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Rows of {@code media} and {@code media_ref}. */
public interface MediaStore {

  StoredMedia createPending(
      Long ownerId, String objectKey, String contentType, long sizeBytes, Instant now);

  Optional<StoredMedia> findById(Long id);

  /** Those that exist, in no particular order. */
  List<StoredMedia> findAllById(Collection<Long> ids);

  /** Moves a PENDING row to READY; false when it was not PENDING any more. */
  boolean markReady(Long id, ImageInfo image, long sizeBytes);

  void delete(Long id);

  /**
   * The READY pictures among {@code ids} that {@code ownerId} owns, locked against the clean-up
   * until the caller's transaction ends.
   */
  Set<Long> lockReadyOwned(Collection<Long> ids, Long ownerId);

  void replaceReferences(MediaOwner owner, Map<MediaField, Set<Long>> idsByField);

  List<MediaReference> referencesOf(Long mediaId);

  /**
   * Up to {@code limit} pictures nobody needs: PENDING ones created before {@code pendingBefore},
   * and READY ones without a reference created before {@code unusedBefore}.
   */
  List<StoredMedia> findPurgeable(Instant pendingBefore, Instant unusedBefore, int limit);

  /**
   * Holds the row until the caller's transaction ends; true when it exists and no content uses it,
   * which then stays so, because taking a picture needs a share lock on it.
   */
  boolean lockIfUnreferenced(Long id);

  /** Deletes the row if it is still unreferenced; false when a reference appeared meanwhile. */
  boolean deleteIfUnreferenced(Long id);
}
