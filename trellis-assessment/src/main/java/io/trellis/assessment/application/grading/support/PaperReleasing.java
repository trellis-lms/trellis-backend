package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The one way a release is written. */
@Service
@RequiredArgsConstructor
public class PaperReleasing {
  private final GradeRepository gradeRepository;
  private final RoundClock clock;
  private final MistakeRecorder mistakes;

  /** What a release changed for the student. */
  public enum Outcome {
    /** The latest release already shows this, so nothing was written. */
    UNCHANGED,
    RELEASED,
    /** The first release of the paper, or one with another score than the last. */
    NEW_SCORE
  }

  /**
   * Releases the grade with the round's rules as they are now.
   *
   * @param current where the paper stands before this release
   * @param releasedBy null when nobody released it by hand
   */
  public Outcome release(
      final ExamRound round,
      final ExamGrade grade,
      final PaperStandings.Standing current,
      final Long releasedBy) {
    final RoundSettings settings = round.settings();
    final ExamRelease last = current.release();
    if (last != null && last.gradeId().equals(grade.id()) && shows(last, settings)) {
      return Outcome.UNCHANGED;
    }
    final ExamRelease release =
        new ExamRelease(
            null,
            grade.attemptId(),
            last == null ? ExamRelease.FIRST_NUMBER : last.number() + 1,
            grade.id(),
            settings.release(),
            settings.threshold(),
            settings.hideIncorrectAnswers(),
            releasedBy,
            clock.now());
    gradeRepository.release(release);
    mistakes.released(round, grade, release);
    return PaperStanding.tellsStudent(
            last == null ? null : current.released().score(), grade.score())
        ? Outcome.NEW_SCORE
        : Outcome.RELEASED;
  }

  private static boolean shows(final ExamRelease release, final RoundSettings settings) {
    return release.rules().equals(settings.release())
        && release.threshold().compareTo(settings.threshold()) == 0
        && release.hideIncorrectAnswers() == settings.hideIncorrectAnswers();
  }
}
