package io.trellis.platform.media.infrastructure.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code media} (ADR 0004). */
public interface MediaJpaRepository extends JpaRepository<MediaEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE media
             SET status = 'READY',
                 content_type = :contentType,
                 size_bytes = :sizeBytes,
                 width = :width,
                 height = :height
           WHERE id = :id
             AND status = 'PENDING'
          """,
      nativeQuery = true)
  int markReady(
      @Param("id") Long id,
      @Param("contentType") String contentType,
      @Param("sizeBytes") long sizeBytes,
      @Param("width") Integer width,
      @Param("height") Integer height);

  /** Share locks keep the clean-up from deleting a picture a save is about to reference. */
  @Query(
      value =
          """
          SELECT *
            FROM media
           WHERE id IN (:ids)
             AND owner_id = :ownerId
             AND status = 'READY'
             FOR SHARE
          """,
      nativeQuery = true)
  List<MediaEntity> lockReadyOwned(
      @Param("ids") Collection<Long> ids, @Param("ownerId") Long ownerId);

  @Query(
      value =
          """
          SELECT m.*
            FROM media m
           WHERE (m.status = 'PENDING' AND m.created_at < :pendingBefore)
              OR (m.status = 'READY' AND m.created_at < :unusedBefore
                  AND NOT EXISTS (SELECT 1 FROM media_ref r WHERE r.media_id = m.id))
           ORDER BY m.created_at, m.id
           LIMIT :limit
          """,
      nativeQuery = true)
  List<MediaEntity> findPurgeable(
      @Param("pendingBefore") Instant pendingBefore,
      @Param("unusedBefore") Instant unusedBefore,
      @Param("limit") int limit);

  /** Waits out a save that is taking the picture, so the delete after it sees the reference. */
  @Query(value = "SELECT id FROM media WHERE id = :id FOR UPDATE", nativeQuery = true)
  List<Long> lock(@Param("id") Long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM media m
           WHERE m.id = :id
             AND NOT EXISTS (SELECT 1 FROM media_ref r WHERE r.media_id = m.id)
          """,
      nativeQuery = true)
  int deleteIfUnreferenced(@Param("id") Long id);
}
