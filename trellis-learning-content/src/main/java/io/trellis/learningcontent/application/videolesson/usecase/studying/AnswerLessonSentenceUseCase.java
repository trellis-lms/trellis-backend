package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.PracticeAnswerMapper;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PracticeAnswerLog;
import io.trellis.learningcontent.application.video.support.PracticeAttempt;
import io.trellis.learningcontent.application.video.support.PracticeSentence;
import io.trellis.learningcontent.application.video.support.PracticeSentences;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.videolesson.support.LessonWork;
import io.trellis.learningcontent.application.videolesson.view.LessonAnswerView;
import io.trellis.learningcontent.domain.video.model.PracticeGrade;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.videolesson.policy.LessonAnswerRules;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A rating or a dictation of a key sentence. It counts on the assignment and goes into the same
 * practice history as the student's own videos, so streak and sentence cards work as there. An
 * answer id is stored once per student, so one answer sent many times counts once, also when it is
 * sent for two assignments at once.
 */
@Service
@RequiredArgsConstructor
public class AnswerLessonSentenceUseCase {
  private final LessonWork work;
  private final VideoLearners learners;
  private final PracticeAnswerLog answerLog;
  private final PracticeSentences sentences;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video-assignment.answer")
  public LessonAnswerView execute(
      final RequestContext ctx,
      final String id,
      final int cueIndex,
      final AnswerLessonSentenceCommand command) {
    final Violations violations = new Violations();
    LessonAnswerRules.check(
        command.clientAnswerId(),
        command.kind(),
        command.selfRating(),
        command.typed(),
        violations);
    violations.throwIfAny();

    final Instant now = DatabaseInstants.now(clock);
    // Before the progress is held: a first-time learner row would otherwise be waited for.
    final VideoLearner learner = learners.resolve(ctx);
    final boolean shadowing = command.kind() == PracticeExerciseKind.SHADOWING;
    final LessonWork.Sentence sentence =
        work.hold(ctx, id, cueIndex, shadowing ? LessonStep.SHADOW : LessonStep.DICTATION, now);
    final Optional<PracticeAnswerLog.Logged> logged =
        answerLog.append(learner, toAttempt(command, sentence), command.clientAnswerId(), now);
    if (logged.isEmpty()) {
      return new LessonAnswerView(
          work.progressOf(sentence.assignment(), sentence.progress().studentId()), false, null);
    }

    final PracticeGrade grade = logged.get().grade();
    return new LessonAnswerView(
        work.record(
            sentence,
            before ->
                shadowing
                    ? before.shadowed(command.selfRating(), now)
                    : before.dictated(grade.score(), now),
            now),
        logged.get().cardCreated(),
        PracticeAnswerMapper.toGradingView(logged.get().answer().outcome(), grade));
  }

  /** The exercise as self-study would grade it, on the lesson's own copy of the sentence. */
  private PracticeAttempt toAttempt(
      final AnswerLessonSentenceCommand command, final LessonWork.Sentence sentence) {
    final LessonContent content = sentence.content();
    final LessonCue cue = content.cues().get(sentence.cueIndex());
    final Long transcriptId =
        content.transcriptId() == null ? null : Long.valueOf(content.transcriptId());
    final PracticeSentence practised =
        new PracticeSentence(
            content.videoId(),
            content.language(),
            transcriptId,
            cue.startMs(),
            cue.endMs(),
            cue.text(),
            sentences.piecesOf(transcriptId, cue.startMs(), cue.endMs(), cue.text()),
            null,
            true);
    return new PracticeAttempt(
        practised,
        command.kind(),
        command.kind() == PracticeExerciseKind.DICTATION ? command.typed() : null,
        List.of(),
        command.selfRating(),
        PracticeContext.LESSON,
        content.title(),
        cue.translation());
  }
}
