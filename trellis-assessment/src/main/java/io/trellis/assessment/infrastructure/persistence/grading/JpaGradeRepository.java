package io.trellis.assessment.infrastructure.persistence.grading;

import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaGradeRepository implements GradeRepository {
  private final ExamGradeJpaRepository grades;
  private final ExamGradeItemJpaRepository items;
  private final ExamReleaseJpaRepository releases;

  @Override
  public ExamGrade create(final ExamGrade grade, final List<GradeItem> marked) {
    final ExamGradeEntity saved = grades.saveAndFlush(GradeEntityMapper.toEntity(grade));
    items.saveAllAndFlush(
        marked.stream().map(item -> GradeEntityMapper.toEntity(saved.getId(), item)).toList());
    return GradeEntityMapper.toGrade(saved);
  }

  @Override
  public void release(final ExamRelease release) {
    releases.saveAndFlush(GradeEntityMapper.toEntity(release));
  }

  @Override
  public List<ExamGrade> currentGradesOf(final Collection<Long> attemptIds) {
    if (attemptIds.isEmpty()) {
      return List.of();
    }
    return grades.currentOf(attemptIds.toArray(Long[]::new)).stream()
        .map(GradeEntityMapper::toGrade)
        .toList();
  }

  @Override
  public List<ExamRelease> latestReleasesOf(final Collection<Long> attemptIds) {
    if (attemptIds.isEmpty()) {
      return List.of();
    }
    return releases.latestOf(attemptIds.toArray(Long[]::new)).stream()
        .map(GradeEntityMapper::toRelease)
        .toList();
  }

  @Override
  public List<ExamGrade> gradesById(final Collection<Long> gradeIds) {
    if (gradeIds.isEmpty()) {
      return List.of();
    }
    return grades.findAllById(gradeIds).stream().map(GradeEntityMapper::toGrade).toList();
  }

  @Override
  public List<ExamGrade> gradesOf(final Long attemptId) {
    return grades.ofAttempt(attemptId).stream().map(GradeEntityMapper::toGrade).toList();
  }

  @Override
  public List<GradeItem> itemsOf(final Long gradeId) {
    return items.ofGrade(gradeId).stream().map(GradeEntityMapper::toItem).toList();
  }
}
