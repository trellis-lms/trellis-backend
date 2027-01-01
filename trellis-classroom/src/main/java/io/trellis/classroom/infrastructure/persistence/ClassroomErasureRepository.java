package io.trellis.classroom.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the rows an account erasure touches (ADR 0004). */
public interface ClassroomErasureRepository extends Repository<TeachingClassEntity, Long> {

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT EXISTS (SELECT 1 FROM teaching_class WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM teaching_class_member WHERE student_id = :userId)
              OR EXISTS (SELECT 1 FROM teaching_class_invite
                          WHERE accepted_by = :userId OR created_by = :userId)
              OR EXISTS (SELECT 1 FROM class_post WHERE author_id = :userId)
          """)
  boolean holdsData(long userId);

  @Query(
      nativeQuery = true,
      value =
          "SELECT CAST(id AS text) FROM teaching_class_invite WHERE accepted_by = :userId ORDER BY id")
  List<String> acceptedInviteIds(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE teaching_class_member SET removed_at = :now
           WHERE student_id = :userId AND removed_at IS NULL
          """)
  void endStays(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE teaching_class_invite
             SET state = 'REVOKED', revoked_at = :now, version = version + 1
           WHERE state = 'PENDING'
             AND class_id IN (SELECT id FROM teaching_class WHERE owner_id = :userId)
          """)
  void revokeInvites(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE teaching_class SET archived_at = :now, version = version + 1, updated_at = :now
           WHERE owner_id = :userId AND archived_at IS NULL
          """)
  void archiveClasses(long userId, Instant now);
}
