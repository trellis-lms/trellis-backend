package io.trellis.platform.media.infrastructure.persistence;

import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReference;
import io.trellis.platform.media.application.model.ImageInfo;
import io.trellis.platform.media.application.model.StoredMedia;
import io.trellis.platform.media.application.port.MediaStore;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaMediaStore implements MediaStore {
  private final MediaJpaRepository media;
  private final MediaRefJpaRepository refs;

  @Override
  public StoredMedia createPending(
      final Long ownerId,
      final String objectKey,
      final String contentType,
      final long sizeBytes,
      final Instant now) {
    return MediaEntityMapper.toStoredMedia(
        media.save(
            MediaEntityMapper.toNewPending(ownerId, objectKey, contentType, sizeBytes, now)));
  }

  @Override
  public Optional<StoredMedia> findById(final Long id) {
    return media.findById(id).map(MediaEntityMapper::toStoredMedia);
  }

  @Override
  public List<StoredMedia> findAllById(final Collection<Long> ids) {
    return media.findAllById(ids).stream().map(MediaEntityMapper::toStoredMedia).toList();
  }

  @Override
  public boolean markReady(final Long id, final ImageInfo image, final long sizeBytes) {
    return media.markReady(id, image.contentType(), sizeBytes, image.width(), image.height()) == 1;
  }

  @Override
  public void delete(final Long id) {
    media.deleteById(id);
  }

  @Override
  public Set<Long> lockReadyOwned(final Collection<Long> ids, final Long ownerId) {
    if (ids.isEmpty()) {
      return Set.of();
    }
    return media.lockReadyOwned(ids, ownerId).stream()
        .map(MediaEntity::getId)
        .collect(Collectors.toSet());
  }

  @Override
  public void replaceReferences(
      final MediaOwner owner, final Map<MediaField, Set<Long>> idsByField) {
    refs.deleteByOwner(owner.module(), owner.type(), owner.id());
    final List<MediaRefEntity> rows = new ArrayList<>();
    idsByField.forEach(
        (field, ids) -> ids.forEach(id -> rows.add(MediaEntityMapper.toNewRef(id, owner, field))));
    refs.saveAll(rows);
  }

  @Override
  public List<MediaReference> referencesOf(final Long mediaId) {
    return refs.findByMedia(mediaId).stream().map(MediaEntityMapper::toReference).toList();
  }

  @Override
  public List<StoredMedia> findPurgeable(
      final Instant pendingBefore, final Instant unusedBefore, final int limit) {
    return media.findPurgeable(pendingBefore, unusedBefore, limit).stream()
        .map(MediaEntityMapper::toStoredMedia)
        .toList();
  }

  @Override
  public boolean lockIfUnreferenced(final Long id) {
    return !media.lock(id).isEmpty() && refs.findByMedia(id).isEmpty();
  }

  @Override
  public boolean deleteIfUnreferenced(final Long id) {
    return media.deleteIfUnreferenced(id) == 1;
  }
}
