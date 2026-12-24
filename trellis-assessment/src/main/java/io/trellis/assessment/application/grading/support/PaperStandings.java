package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Where papers stand for their teacher. Three queries, however many papers. */
@Service
@RequiredArgsConstructor
public class PaperStandings {
  private final GradeRepository gradeRepository;

  /**
   * @param grade the current grade, or null before the paper is marked
   * @param release the latest release, or null before the first
   * @param released the grade that release pinned, or null with it
   */
  public record Standing(ExamGrade grade, ExamRelease release, ExamGrade released) {
    public boolean waiting() {
      return grade == null || grade.pendingCount() > 0;
    }

    /** Null before the paper is marked. */
    public PaperStatus status() {
      return grade == null
          ? null
          : PaperStanding.status(
              waiting(), grade.score(), released == null ? null : released.score());
    }

    public Integer number() {
      return grade == null ? null : grade.number();
    }

    public BigDecimal score() {
      return grade == null ? null : grade.score();
    }

    public BigDecimal maxScore() {
      return grade == null ? null : grade.maxScore();
    }

    public Instant releasedAt() {
      return release == null ? null : release.createdAt();
    }

    public PaperStanding.Candidate candidate(final ExamAttempt attempt) {
      return new PaperStanding.Candidate(attempt.id(), attempt.number(), score(), waiting());
    }
  }

  /** An entry for every id. */
  public Map<Long, Standing> of(final Collection<Long> attemptIds) {
    final Map<Long, ExamGrade> current =
        gradeRepository.currentGradesOf(attemptIds).stream()
            .collect(Collectors.toMap(ExamGrade::attemptId, Function.identity()));
    final Map<Long, ExamRelease> releases =
        gradeRepository.latestReleasesOf(attemptIds).stream()
            .collect(Collectors.toMap(ExamRelease::attemptId, Function.identity()));
    final List<Long> pinned = releases.values().stream().map(ExamRelease::gradeId).toList();
    final Map<Long, ExamGrade> released =
        gradeRepository.gradesById(pinned).stream()
            .collect(Collectors.toMap(ExamGrade::id, Function.identity()));
    return attemptIds.stream()
        .distinct()
        .collect(
            Collectors.toMap(
                Function.identity(),
                id -> {
                  final ExamRelease release = releases.get(id);
                  return new Standing(
                      current.get(id),
                      release,
                      release == null ? null : released.get(release.gradeId()));
                }));
  }
}
