package io.trellis.learningcontent.infrastructure.persistence.review;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code practice_study_day} (ADR 0004). */
public interface PracticeStudyDayJpaRepository extends JpaRepository<PracticeStudyDayEntity, Long> {
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO practice_study_day (learner_id, study_date)
          VALUES (:learnerId, :studyDate)
          ON CONFLICT (learner_id, study_date) DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAbsent(@Param("learnerId") long learnerId, @Param("studyDate") LocalDate studyDate);
}
