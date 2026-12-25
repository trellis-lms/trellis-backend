package io.trellis.assessment.infrastructure.persistence.link;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_guest} (ADR 0004). */
public interface ExamRoundGuestJpaRepository extends JpaRepository<ExamRoundGuestEntity, Long> {
  @Query(
      value =
          """
          SELECT g.* FROM exam_round_guest g
           WHERE g.id = ANY(CAST(:ids AS bigint[])) AND g.cleared_at IS NULL
          """,
      nativeQuery = true)
  List<ExamRoundGuestEntity> withDetails(@Param("ids") Long[] ids);

  /** One query, so the link is not loaded before its round is locked. */
  @Query(
      value =
          """
          SELECT g.* FROM exam_round_guest g
            JOIN exam_round_link l ON l.id = g.link_id
           WHERE g.token_hash = :keyHash AND l.code = :code
          """,
      nativeQuery = true)
  Optional<ExamRoundGuestEntity> findByKeyAndCode(
      @Param("keyHash") String keyHash, @Param("code") String code);

  @Modifying
  @Query(
      value = "UPDATE exam_round_guest SET last_seen_at = :at WHERE id = :id",
      nativeQuery = true)
  void seen(@Param("id") Long id, @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT g.id AS "id", g.cleared_at AS "clearedAt" FROM exam_round_guest g
           WHERE g.id = ANY(CAST(:ids AS bigint[])) AND g.cleared_at IS NOT NULL
          """,
      nativeQuery = true)
  List<ClearedRow> cleared(@Param("ids") Long[] ids);

  interface ClearedRow {
    Long getId();

    Instant getClearedAt();
  }

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_guest SET last_seen_at = :at
           WHERE id = :id AND cleared_at IS NULL
          """,
      nativeQuery = true)
  int hold(@Param("id") Long id, @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT g.cleared_at IS NULL FROM exam_round_guest g
           WHERE g.id = :id AND g.round_id = :roundId
             AND EXISTS (
               SELECT 1 FROM exam_round r WHERE r.id = g.round_id AND r.owner_id = :ownerId)
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<Boolean> lockDetailsKept(
      @Param("ownerId") Long ownerId, @Param("roundId") Long roundId, @Param("id") Long id);

  /*
   * A guest is always older than the moment their round stopped or they were last seen, so the
   * created_at bound changes nothing but lets ix_exam_round_guest_uncleared narrow the scan.
   */
  @Query(
      value =
          """
          SELECT g.id FROM exam_round_guest g
            JOIN exam_round r ON r.id = g.round_id
           WHERE g.cleared_at IS NULL
             AND g.created_at < :cutoff
             AND ((r.state IN ('CLOSED', 'ARCHIVED') AND r.closed_at < :cutoff)
               OR (r.state = 'CANCELLED' AND r.updated_at < :cutoff)
               OR (r.state IN ('SCHEDULED', 'OPEN')
                   AND (r.closes_at < :cutoff
                     OR (r.closes_at IS NULL AND g.last_seen_at < :cutoff))))
             AND NOT EXISTS (
               SELECT 1 FROM exam_attempt a
                WHERE a.round_id = g.round_id AND a.guest_id = g.id AND a.state = 'RUNNING')
           ORDER BY g.created_at
           LIMIT :limit
             FOR UPDATE OF g SKIP LOCKED
          """,
      nativeQuery = true)
  List<Long> lockExpired(@Param("cutoff") Instant cutoff, @Param("limit") int limit);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant p SET alias = NULL
            FROM exam_round_guest g
           WHERE g.id = ANY(CAST(:ids AS bigint[]))
             AND p.round_id = g.round_id AND p.guest_id = g.id
             AND p.alias IS NOT NULL
          """,
      nativeQuery = true)
  void clearAliases(@Param("ids") Long[] ids);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_attempt_event SET client_address = NULL, user_agent = NULL
           WHERE attempt_id IN (
                   SELECT a.id FROM exam_attempt a
                    WHERE a.guest_id = ANY(CAST(:ids AS bigint[])))
             AND (client_address IS NOT NULL OR user_agent IS NOT NULL)
          """,
      nativeQuery = true)
  void clearClients(@Param("ids") Long[] ids);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_guest
             SET name = NULL, email = NULL, token_hash = NULL, cleared_at = :at
           WHERE id = ANY(CAST(:ids AS bigint[])) AND cleared_at IS NULL
          """,
      nativeQuery = true)
  void clearOwnDetails(@Param("ids") Long[] ids, @Param("at") Instant at);

  /* last_seen_at is checked on the row itself, so a start committing meanwhile is seen. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM exam_round_guest
           WHERE id IN (
             SELECT g.id FROM exam_round_guest g
              WHERE g.cleared_at IS NULL
                AND g.created_at < :createdBefore
                AND g.last_seen_at < :idleBefore
                AND NOT EXISTS (SELECT 1 FROM exam_attempt a WHERE a.guest_id = g.id)
                AND NOT EXISTS (
                  SELECT 1 FROM exam_round_participant p
                   WHERE p.round_id = g.round_id AND p.guest_id = g.id)
              ORDER BY g.created_at
              LIMIT :limit
                FOR UPDATE SKIP LOCKED)
          """,
      nativeQuery = true)
  int deleteUnused(
      @Param("createdBefore") Instant createdBefore,
      @Param("idleBefore") Instant idleBefore,
      @Param("limit") int limit);
}
