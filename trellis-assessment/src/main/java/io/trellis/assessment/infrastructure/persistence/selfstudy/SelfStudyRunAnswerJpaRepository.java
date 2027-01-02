package io.trellis.assessment.infrastructure.persistence.selfstudy;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code self_study_run_answer} (ADR 0004). */
public interface SelfStudyRunAnswerJpaRepository
    extends JpaRepository<SelfStudyRunAnswerEntity, Long> {
  @Query(
      value =
          """
          SELECT a.* FROM self_study_run_answer a
           WHERE a.run_id = :runId
           ORDER BY a.position
          """,
      nativeQuery = true)
  List<SelfStudyRunAnswerEntity> ofRun(@Param("runId") Long runId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM self_study_run_answer
           WHERE run_id IN (SELECT r.id FROM self_study_run r WHERE r.set_id = :setId)
          """,
      nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);
}
