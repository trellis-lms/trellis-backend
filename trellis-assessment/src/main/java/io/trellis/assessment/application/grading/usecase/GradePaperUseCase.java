package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.grading.support.HandGrading;
import io.trellis.assessment.application.grading.support.PaperReleasing;
import io.trellis.assessment.application.grading.support.PaperStandings;
import io.trellis.assessment.application.grading.support.PaperViews;
import io.trellis.assessment.application.grading.support.TeacherPapers;
import io.trellis.assessment.application.grading.view.PaperView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundNotices;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ScoreChange;
import io.trellis.assessment.domain.grading.policy.HandMarking;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.Violation;
import io.trellis.notification.api.InboxItems;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scores the questions a person has to, as a new grade; the earlier ones stay. The round's lock
 * makes two tabs take turns, and the one that read an older grade is refused.
 */
@Service
@RequiredArgsConstructor
public class GradePaperUseCase {
  static final String AUDIT_ACTION = "exam-attempt.graded";

  private static final int SCORE_DECIMALS = 2;

  private final TeacherPapers teacherPapers;
  private final GradeRepository gradeRepository;
  private final HandGrading handGrading;
  private final PaperViews views;
  private final RoundRepository roundRepository;
  private final RoundEvents events;
  private final PaperStandings standings;
  private final PaperReleasing releasing;
  private final RoundNotices notices;
  private final InboxItems inboxItems;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamAttempt.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-attempt.grade")
  public PaperView execute(
      final RequestContext ctx,
      final String id,
      final Integer gradeNumber,
      final List<ScoreChange> changes,
      final String reason) {
    final TeacherPapers.TeacherPaper paper = teacherPapers.requireForUpdate(ctx, id);
    final ExamRound round = paper.round();
    final ExamAttempt attempt = paper.attempt();
    requireMarkable(round, attempt);
    if (gradeNumber == null) {
      final String field = AssessmentMessages.Fields.GRADE_NUMBER;
      throw AssessmentErrors.gradeInvalid(
          List.of(
              new Violation(
                  field,
                  AssessmentViolationCodes.REQUIRED,
                  AssessmentMessages.FIELD_REQUIRED.formatted(field))));
    }
    final ExamGrade current =
        gradeRepository.currentGradesOf(List.of(attempt.id())).stream()
            .filter(grade -> grade.number() == gradeNumber)
            .findFirst()
            .orElseThrow(() -> stale(attempt.taker()));
    final List<GradeItem> before = gradeRepository.itemsOf(current.id());
    final List<GradeItem> after =
        handGrading.apply(before, views.manualQuestions(round, attempt), changes);
    if (!unchanged(before, after)) {
      final ExamGrade next =
          store(ctx, paper, current, after, handGrading.reason(before, after, reason));
      if (current.pendingCount() > 0 && next.pendingCount() == 0) {
        releaseBySetting(ctx, paper, next);
      }
    }
    return views.viewOf(round, attempt);
  }

  /** Scoring the last waiting question does what handing in would have done by itself. */
  private void releaseBySetting(
      final RequestContext ctx, final TeacherPapers.TeacherPaper paper, final ExamGrade grade) {
    final ExamRound round = paper.round();
    final RoundSettings settings = round.settings();
    final PaperStandings.Standing standing =
        standings.of(List.of(grade.attemptId())).get(grade.attemptId());
    if (standing.release() != null || !ResultDisclosure.opensAtHandIn(settings)) {
      return;
    }
    releasing.release(round, grade, standing, null);
    final Taker taker = paper.attempt().taker();
    events.record(ctx, round.id(), RoundAction.RELEASED, taker, null);
    final boolean restricted =
        roundRepository.participantsOf(round.id()).stream()
            .anyMatch(row -> row.taker().equals(taker) && row.restrictedAt() != null);
    if (!restricted) {
      notices.resultsReleased(
          ctx,
          round,
          List.of(new RoundNotices.ReleasedResult(taker, grade.attemptId(), grade.number())));
    }
  }

  private void requireMarkable(final ExamRound round, final ExamAttempt attempt) {
    final RoundState state = round.stateAt(clock.now());
    if (state == RoundState.CANCELLED) {
      throw AssessmentErrors.roundState(round.id().toString(), state);
    }
    final boolean voided =
        roundRepository.participantsOf(round.id()).stream()
            .anyMatch(row -> row.taker().equals(attempt.taker()) && row.invalidatedAt() != null);
    if (voided) {
      throw RoundParticipants.stateRefusal(attempt.taker());
    }
  }

  private static TrellisException stale(final Taker taker) {
    return taker.isGuest()
        ? AssessmentErrors.gradeStale(List.of(), List.of(taker.guestIdText()))
        : AssessmentErrors.gradeStale(List.of(taker.studentIdText()), List.of());
  }

  private static boolean unchanged(final List<GradeItem> before, final List<GradeItem> after) {
    for (int i = 0; i < before.size(); i++) {
      if (!HandMarking.same(before.get(i), after.get(i))) {
        return false;
      }
    }
    return true;
  }

  private ExamGrade store(
      final RequestContext ctx,
      final TeacherPapers.TeacherPaper paper,
      final ExamGrade current,
      final List<GradeItem> items,
      final String why) {
    final ExamGrade next =
        gradeRepository.create(
            new ExamGrade(
                null,
                current.attemptId(),
                current.number() + 1,
                items.stream()
                    .map(GradeItem::points)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(SCORE_DECIMALS, RoundingMode.UNNECESSARY),
                current.maxScore(),
                (int) items.stream().filter(GradeItem::pending).count(),
                Caller.ownerId(ctx),
                why,
                clock.now()),
            items);
    events.record(ctx, paper.round().id(), RoundAction.GRADED, paper.attempt().taker(), why);
    if (next.pendingCount() == 0) {
      inboxItems.markRead(
          paper.round().ownerId(),
          InboxItemKind.HAND_IN,
          InboxTargetType.EXAM_ATTEMPT,
          next.attemptId());
    }
    return next;
  }
}
