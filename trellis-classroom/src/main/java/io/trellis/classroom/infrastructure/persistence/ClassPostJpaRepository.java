package io.trellis.classroom.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code class_post} (ADR 0004). */
public interface ClassPostJpaRepository extends JpaRepository<ClassPostEntity, Long> {
  @Query(value = "SELECT p.class_id FROM class_post p WHERE p.id = :id", nativeQuery = true)
  Optional<Long> classIdOf(@Param("id") Long id);

  @Query(value = "SELECT p.* FROM class_post p WHERE p.id = :id FOR UPDATE", nativeQuery = true)
  Optional<ClassPostEntity> lockForUpdate(@Param("id") Long id);

  /** A range of the list index: unpinned rows all sit at the epoch. */
  @Query(
      value =
          """
          SELECT count(*) FROM class_post p
           WHERE p.class_id = :classId AND p.pin_order > TIMESTAMPTZ '1970-01-01 00:00:00+00'
          """,
      nativeQuery = true)
  long countPinned(@Param("classId") Long classId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE class_post
             SET title = :title,
                 body = :body,
                 state = :state,
                 pinned_at = :pinnedAt,
                 published_at = :publishedAt,
                 edited_at = :editedAt,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND version = :version - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("title") String title,
      @Param("body") String body,
      @Param("state") String state,
      @Param("pinnedAt") Instant pinnedAt,
      @Param("publishedAt") Instant publishedAt,
      @Param("editedAt") Instant editedAt,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM class_post WHERE id = :id AND version = :version", nativeQuery = true)
  int deleteIfVersionMatches(@Param("id") Long id, @Param("version") long version);
}
