package io.trellis.assessment.application.livechallenge.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveNotices;
import io.trellis.assessment.application.livechallenge.support.LiveRoomExpiry;
import io.trellis.assessment.application.livechallenge.support.LiveViews;
import io.trellis.assessment.application.livechallenge.view.CreatedLiveChallengeView;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundAudiences;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.assessment.domain.livechallenge.policy.LiveQuestions;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens a room for one class from the teacher's exam, pinning its latest revision and keeping the
 * questions a challenge can ask. The students are told through their bell.
 */
@Service
@RequiredArgsConstructor
public class CreateLiveChallengeUseCase {
  static final String AUDIT_ACTION = "live-challenge.created";

  private final QuestionSetLoader examLoader;
  private final AttemptPapers papers;
  private final RoundAudiences audiences;
  private final RoundRepository rounds;
  private final LiveChallengeRepository repository;
  private final LiveRoomExpiry expiry;
  private final LiveViews views;
  private final LiveNotices notices;
  private final ClassRoster classRoster;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.LIVE_CHALLENGE_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = LiveChallenge.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "live-challenge.create")
  public CreatedLiveChallengeView execute(
      final RequestContext ctx,
      final CreateLiveChallengeCommand command,
      final String idempotencyKey) {
    final LiveRules rules = command.rules();
    if (rules.secondsPerQuestion() < LiveRules.MIN_SECONDS
        || rules.secondsPerQuestion() > LiveRules.MAX_SECONDS) {
      throw AssessmentErrors.liveSecondsOutOfRange(LiveRules.MIN_SECONDS, LiveRules.MAX_SECONDS);
    }

    final Long ownerId = Caller.ownerId(ctx);
    final Long classId =
        Caller.parseId(command.classId())
            .orElseThrow(() -> AssessmentErrors.roundClassNotFound(command.classId()));
    audiences.holdActive(List.of(classId));
    final QuestionSet exam = examLoader.requireOwned(ctx, command.examId());
    audiences.requireClasses(ownerId, List.of(classId));

    final int revision = exam.latestRevision();
    final List<AttemptPapers.Question> all = papers.read(exam.id(), revision).questions();
    final List<Long> asked =
        all.stream()
            .filter(question -> LiveQuestions.askable(question.body()))
            .limit(LiveRules.MAX_QUESTIONS)
            .map(AttemptPapers.Question::questionRevisionId)
            .toList();
    if (asked.isEmpty()) {
      throw AssessmentErrors.liveWithoutQuestion();
    }

    final Instant now = clock.instant();
    if (!command.confirmExamInUse() && rounds.usesExam(exam.id(), now)) {
      throw AssessmentErrors.liveExamInUse(command.examId());
    }

    expiry.expire(classId, List.of());
    final LiveChallenge draft =
        LiveChallenge.builder()
            .classId(classId)
            .ownerId(ownerId)
            .questionSetId(exam.id())
            .revision(revision)
            .rules(rules)
            .phase(LiveChallengePhase.LOBBY)
            .questionCount(asked.size())
            .skippedCount(all.size() - asked.size())
            .createdAt(now)
            .build();
    final Long id =
        repository
            .create(draft, asked)
            .orElseThrow(() -> AssessmentErrors.liveClassBusy(command.classId()));

    final LiveChallenge room = draft.toBuilder().id(id).build();
    final LiveChallengeHeadView head = views.headOf(room);
    notices.opened(
        ctx,
        room,
        head.examTitle(),
        head.className(),
        classRoster.activeMembersOf(List.of(classId)).stream()
            .map(ClassMembership::studentId)
            .toList());
    return new CreatedLiveChallengeView(id.toString(), asked.size(), draft.skippedCount());
  }
}
