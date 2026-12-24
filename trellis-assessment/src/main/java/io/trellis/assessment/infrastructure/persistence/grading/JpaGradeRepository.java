package io.trellis.assessment.infrastructure.persistence.grading;

import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaGradeRepository implements GradeRepository {
  private final ExamGradeJpaRepository grades;
  private final ExamGradeItemJpaRepository items;

  @Override
  public ExamGrade create(final ExamGrade grade, final List<GradeItem> marked) {
    final ExamGradeEntity saved = grades.saveAndFlush(GradeEntityMapper.toEntity(grade));
    items.saveAllAndFlush(
        marked.stream().map(item -> GradeEntityMapper.toEntity(saved.getId(), item)).toList());
    return GradeEntityMapper.toGrade(saved);
  }
}
