package io.trellis.learningcontent.infrastructure.persistence.video;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data over {@code video_practice_blank}. */
public interface VideoPracticeBlankJpaRepository
    extends JpaRepository<VideoPracticeBlankEntity, Long> {
  @Query(
      value =
          """
          SELECT b.* FROM video_practice_blank b
           WHERE b.answer_id IN (:answerIds)
           ORDER BY b.answer_id, b.position
          """,
      nativeQuery = true)
  List<VideoPracticeBlankEntity> ofAnswers(@Param("answerIds") List<Long> answerIds);
}
