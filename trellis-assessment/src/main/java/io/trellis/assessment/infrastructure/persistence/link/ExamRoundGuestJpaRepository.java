package io.trellis.assessment.infrastructure.persistence.link;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
