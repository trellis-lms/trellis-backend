package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.api.dto.PaperStatus;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/** Which of a student's papers in a round counts, which one opens, and where a paper stands. */
public final class PaperStanding {
  private PaperStanding() {}

  /**
   * One handed-in paper of one student.
   *
   * @param number which attempt it is
   * @param waiting some question still waits for a score
   */
  public record Candidate(Long attemptId, int number, BigDecimal score, boolean waiting) {}

  /** The highest fully marked paper, the earlier one on a tie. */
  public static Optional<Candidate> counted(final Collection<Candidate> papers) {
    return papers.stream()
        .filter(paper -> !paper.waiting())
        .max(
            Comparator.comparing(Candidate::score)
                .thenComparing(Candidate::number, Comparator.reverseOrder()));
  }

  /** The newest paper while it waits for marking, else the counted one. */
  public static Optional<Candidate> opened(final Collection<Candidate> papers) {
    return papers.stream()
        .max(Comparator.comparingInt(Candidate::number))
        .filter(Candidate::waiting)
        .or(() -> counted(papers));
  }

  /**
   * Whether a release is news to the student: the paper's first, or one with another score.
   *
   * @param releasedScore the score released last, or null before the first release
   */
  public static boolean tellsStudent(final BigDecimal releasedScore, final BigDecimal score) {
    return releasedScore == null || score.compareTo(releasedScore) != 0;
  }

  /**
   * The one state the teacher sees.
   *
   * @param releasedScore the score of the released grade, or null for a paper never released
   */
  public static PaperStatus status(
      final boolean waiting, final BigDecimal score, final BigDecimal releasedScore) {
    if (releasedScore != null) {
      return score.compareTo(releasedScore) == 0 ? PaperStatus.RELEASED : PaperStatus.CHANGED;
    }
    return waiting ? PaperStatus.TO_MARK : PaperStatus.READY;
  }
}
