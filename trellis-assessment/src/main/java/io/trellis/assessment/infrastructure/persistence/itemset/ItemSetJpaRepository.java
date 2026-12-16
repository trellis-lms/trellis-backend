package io.trellis.assessment.infrastructure.persistence.itemset;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Native SQL over {@code item_set} (ADR 0004). Listing is a keyset page and lives in the adapter.
 */
public interface ItemSetJpaRepository extends JpaRepository<ItemSetEntity, Long> {

  /** Optimistic write: the row moves only if it still holds the version the caller read. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE item_set
             SET title = :title,
                 description = :description,
                 tag = :tag,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("title") String title,
      @Param("description") String description,
      @Param("tag") String tag,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedVersion") long expectedVersion);

  /** Advances the version when only the items changed. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE item_set
             SET version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int recordItemsChangedIfVersionMatches(
      @Param("id") Long id,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "DELETE FROM item_set WHERE id = :id AND version = :expectedVersion",
      nativeQuery = true)
  int deleteIfVersionMatches(@Param("id") Long id, @Param("expectedVersion") long expectedVersion);
}
