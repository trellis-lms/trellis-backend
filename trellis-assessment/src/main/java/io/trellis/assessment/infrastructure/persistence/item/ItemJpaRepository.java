package io.trellis.assessment.infrastructure.persistence.item;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code item_set_item} (ADR 0004). */
public interface ItemJpaRepository extends JpaRepository<ItemEntity, Long> {

  @Query(
      value = "SELECT i.* FROM item_set_item i WHERE i.item_set_id = :itemSetId AND i.id = :itemId",
      nativeQuery = true)
  Optional<ItemEntity> findInSet(@Param("itemSetId") Long itemSetId, @Param("itemId") Long itemId);

  /** The whole list in one query; the id breaks ties, so the order is total. */
  @Query(
      value =
          """
          SELECT i.* FROM item_set_item i
           WHERE i.item_set_id = :itemSetId
           ORDER BY i.position, i.id
          """,
      nativeQuery = true)
  List<ItemEntity> findAllInSet(@Param("itemSetId") Long itemSetId);

  @Query(
      value = "SELECT count(*) FROM item_set_item WHERE item_set_id = :itemSetId",
      nativeQuery = true)
  int countInSet(@Param("itemSetId") Long itemSetId);

  @Query(
      value =
          "SELECT COALESCE(MAX(position), 0) + 1 FROM item_set_item WHERE item_set_id = :itemSetId",
      nativeQuery = true)
  int positionAfterLastItem(@Param("itemSetId") Long itemSetId);

  /** Optimistic write: the row moves only if it still holds the version the caller read. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE item_set_item
             SET item_type = :type,
                 prompt = :prompt,
                 content = CAST(:content AS jsonb),
                 answer_key = CAST(:answerKey AS jsonb),
                 explanation = :explanation,
                 media_anchor_video_id = :mediaAnchorVideoId,
                 media_anchor_start_ms = :mediaAnchorStartMs,
                 media_anchor_end_ms = :mediaAnchorEndMs,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND item_set_id = :itemSetId
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("itemSetId") Long itemSetId,
      @Param("type") String type,
      @Param("prompt") String prompt,
      @Param("content") String content,
      @Param("answerKey") String answerKey,
      @Param("explanation") String explanation,
      @Param("mediaAnchorVideoId") String mediaAnchorVideoId,
      @Param("mediaAnchorStartMs") Long mediaAnchorStartMs,
      @Param("mediaAnchorEndMs") Long mediaAnchorEndMs,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM item_set_item
           WHERE id = :id
             AND item_set_id = :itemSetId
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int deleteIfVersionMatches(
      @Param("id") Long id,
      @Param("itemSetId") Long itemSetId,
      @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM item_set_item WHERE item_set_id = :itemSetId", nativeQuery = true)
  int deleteAllInSet(@Param("itemSetId") Long itemSetId);

  /**
   * Every position of the set in one statement: the ordinality of an id in the array is its new
   * position, so no loop and no per-item round trip.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE item_set_item i
             SET position = CAST(ordered.position AS integer)
            FROM unnest(CAST(:itemIds AS bigint[])) WITH ORDINALITY AS ordered(id, position)
           WHERE i.id = ordered.id
             AND i.item_set_id = :itemSetId
          """,
      nativeQuery = true)
  int reorder(@Param("itemSetId") Long itemSetId, @Param("itemIds") Long[] itemIds);
}
