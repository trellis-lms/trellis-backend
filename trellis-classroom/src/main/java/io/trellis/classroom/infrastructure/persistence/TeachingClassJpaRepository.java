package io.trellis.classroom.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code teaching_class} (ADR 0004). */
public interface TeachingClassJpaRepository extends JpaRepository<TeachingClassEntity, Long> {
  @Query(value = "SELECT c.* FROM teaching_class c WHERE c.id = :id FOR SHARE", nativeQuery = true)
  Optional<TeachingClassEntity> lockForShare(@Param("id") Long id);

  @Query(value = "SELECT c.* FROM teaching_class c WHERE c.id = :id FOR UPDATE", nativeQuery = true)
  Optional<TeachingClassEntity> lockForUpdate(@Param("id") Long id);

  @Query(
      value = "SELECT c.* FROM teaching_class c WHERE c.owner_id = :ownerId ORDER BY c.id DESC",
      nativeQuery = true)
  List<TeachingClassEntity> ownedBy(@Param("ownerId") Long ownerId);

  /**
   * A projection, not the entity: the caller may have read a class earlier in its transaction, and
   * a cached entity would hide an archive that committed while this waited for the lock.
   */
  @Query(
      value =
          """
          SELECT c.id AS "id", c.owner_id AS "ownerId", c.name AS "name",
                 c.archived_at IS NOT NULL AS "archived"
            FROM teaching_class c
           WHERE c.id = ANY(CAST(:classIds AS bigint[]))
           ORDER BY c.id
             FOR SHARE
          """,
      nativeQuery = true)
  List<LockedHeadRow> lockHeads(@Param("classIds") Long[] classIds);

  interface LockedHeadRow {
    Long getId();

    Long getOwnerId();

    String getName();

    Boolean getArchived();
  }

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE teaching_class
             SET name = :name,
                 description = :description,
                 archived_at = :archivedAt,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND version = :version - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("name") String name,
      @Param("description") String description,
      @Param("archivedAt") Instant archivedAt,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt);

  /** Active members and usable codes per class, one row per class that has either. */
  @Query(
      value =
          """
          SELECT c.id AS "classId",
                 (SELECT count(*) FROM teaching_class_member m
                   WHERE m.class_id = c.id AND m.removed_at IS NULL) AS "students",
                 (SELECT count(*) FROM teaching_class_invite i
                   WHERE i.class_id = c.id AND i.state = :pending AND i.expires_at > :now)
                   AS "openInvites"
            FROM teaching_class c
           WHERE c.id = ANY(CAST(:classIds AS bigint[]))
          """,
      nativeQuery = true)
  List<ClassCountRow> countsOf(
      @Param("classIds") Long[] classIds,
      @Param("pending") String pending,
      @Param("now") Instant now);

  /** Figures over the owner's active classes; a student in two classes counts once. */
  @Query(
      value =
          """
          SELECT (SELECT count(*) FROM teaching_class c
                   WHERE c.owner_id = :ownerId AND c.archived_at IS NULL) AS "activeClasses",
                 (SELECT count(DISTINCT m.student_id)
                    FROM teaching_class_member m
                    JOIN teaching_class c ON c.id = m.class_id
                   WHERE c.owner_id = :ownerId AND c.archived_at IS NULL
                     AND m.removed_at IS NULL) AS "students",
                 (SELECT count(*)
                    FROM teaching_class_invite i
                    JOIN teaching_class c ON c.id = i.class_id
                   WHERE c.owner_id = :ownerId AND c.archived_at IS NULL
                     AND i.state = :pending AND i.expires_at > :now) AS "openInvites"
          """,
      nativeQuery = true)
  ClassTotalsRow totalsOf(
      @Param("ownerId") Long ownerId, @Param("pending") String pending, @Param("now") Instant now);

  interface ClassCountRow {
    Long getClassId();

    Long getStudents();

    Long getOpenInvites();
  }

  interface ClassTotalsRow {
    Long getActiveClasses();

    Long getStudents();

    Long getOpenInvites();
  }
}
