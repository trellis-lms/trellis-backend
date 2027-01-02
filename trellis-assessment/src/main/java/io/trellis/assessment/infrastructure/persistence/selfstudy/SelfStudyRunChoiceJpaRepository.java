package io.trellis.assessment.infrastructure.persistence.selfstudy;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code self_study_run_choice} (ADR 0004). */
public interface SelfStudyRunChoiceJpaRepository
    extends JpaRepository<SelfStudyRunChoiceEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM self_study_run_choice
           WHERE run_id IN (SELECT r.id FROM self_study_run r WHERE r.set_id = :setId)
          """,
      nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);
}
