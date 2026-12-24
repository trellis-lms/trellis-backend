package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.ResultChannel;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * What students may read of their papers now, from each one's latest release and the grade that
 * release pinned, never a newer one. Two queries, however many papers.
 */
@Service
@RequiredArgsConstructor
public class ReleasedPapers {
  private final GradeRepository gradeRepository;
  private final RoundClock clock;

  /**
   * One paper a student asks about.
   *
   * @param barred the student is restricted or invalidated in the round
   */
  public record Asked(Long attemptId, ExamRound round, boolean barred) {}

  /** A paper with at least one part open. */
  public record Released(ExamGrade grade, Set<ResultChannel> open, boolean hideIncorrectAnswers) {
    /** Null while the score is shut. */
    public BigDecimal score() {
      return open.contains(ResultChannel.SCORE) ? grade.score() : null;
    }

    /** Null while the score is shut. */
    public BigDecimal maxScore() {
      return open.contains(ResultChannel.SCORE) ? grade.maxScore() : null;
    }
  }

  /** By attempt id; a paper with nothing open is absent. */
  public Map<Long, Released> of(final List<Asked> papers) {
    final Map<Long, ExamRelease> releases =
        gradeRepository.latestReleasesOf(papers.stream().map(Asked::attemptId).toList()).stream()
            .collect(Collectors.toMap(ExamRelease::attemptId, Function.identity()));
    final Map<Long, ExamGrade> grades =
        gradeRepository
            .gradesById(releases.values().stream().map(ExamRelease::gradeId).toList())
            .stream()
            .collect(Collectors.toMap(ExamGrade::id, Function.identity()));
    final Instant now = clock.now();
    return papers.stream()
        .filter(paper -> releases.containsKey(paper.attemptId()))
        .map(
            paper -> {
              final ExamRelease release = releases.get(paper.attemptId());
              final ExamGrade grade = grades.get(release.gradeId());
              return new Released(
                  grade,
                  ResultDisclosure.openParts(
                      release,
                      grade.score(),
                      paper.round().settings().mode(),
                      paper.round().stateAt(now),
                      paper.barred()),
                  release.hideIncorrectAnswers());
            })
        .filter(released -> !released.open().isEmpty())
        .collect(Collectors.toMap(released -> released.grade().attemptId(), Function.identity()));
  }
}
