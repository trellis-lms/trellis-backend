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
}
