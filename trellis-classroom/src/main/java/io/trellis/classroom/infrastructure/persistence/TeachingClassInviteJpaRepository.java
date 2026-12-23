package io.trellis.classroom.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code teaching_class_invite} (ADR 0004). */
public interface TeachingClassInviteJpaRepository
    extends JpaRepository<TeachingClassInviteEntity, Long> {
  /** A clash on the code inserts nothing instead of failing the transaction. */
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO teaching_class_invite
                 (class_id, code, state, expires_at, created_by, version, created_at)
          VALUES (:classId, :code, :pending, :expiresAt, :createdBy, 1, :now)
          ON CONFLICT (code) DO NOTHING
          """,
      nativeQuery = true)
  int insertIfCodeFree(
      @Param("classId") Long classId,
      @Param("code") String code,
      @Param("pending") String pending,
      @Param("expiresAt") Instant expiresAt,
      @Param("createdBy") Long createdBy,
      @Param("now") Instant now);

  @Query(value = "SELECT i.* FROM teaching_class_invite i WHERE i.code = :code", nativeQuery = true)
  Optional<TeachingClassInviteEntity> findByCode(@Param("code") String code);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE teaching_class_invite
             SET state = :revoked, revoked_at = :now, version = version + 1
           WHERE class_id = :classId AND state = :pending
          """,
      nativeQuery = true)
  int revokePendingOf(
      @Param("classId") Long classId,
      @Param("pending") String pending,
      @Param("revoked") String revoked,
      @Param("now") Instant now);

  @Query(
      value = "SELECT i.class_id FROM teaching_class_invite i WHERE i.code = :code",
      nativeQuery = true)
  Optional<Long> findClassIdByCode(@Param("code") String code);

  @Query(
      value = "SELECT i.* FROM teaching_class_invite i WHERE i.code = :code FOR UPDATE",
      nativeQuery = true)
  Optional<TeachingClassInviteEntity> lockByCode(@Param("code") String code);

  @Query(
      value = "SELECT i.* FROM teaching_class_invite i WHERE i.id = :id FOR UPDATE",
      nativeQuery = true)
  Optional<TeachingClassInviteEntity> lockById(@Param("id") Long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE teaching_class_invite
             SET state = :accepted, accepted_by = :studentId, accepted_at = :now,
                 version = version + 1
           WHERE id = :id AND state = :pending
          """,
      nativeQuery = true)
  int markAccepted(
      @Param("id") Long id,
      @Param("studentId") Long studentId,
      @Param("pending") String pending,
      @Param("accepted") String accepted,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE teaching_class_invite
             SET state = :revoked, revoked_at = :now, version = version + 1
           WHERE id = :id AND state = :pending
          """,
      nativeQuery = true)
  int revoke(
      @Param("id") Long id,
      @Param("pending") String pending,
      @Param("revoked") String revoked,
      @Param("now") Instant now);
}
