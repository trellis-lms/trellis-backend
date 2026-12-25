package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PracticeAnswerLog;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.application.videolesson.support.LessonWork;
import io.trellis.learningcontent.application.videolesson.view.LessonAnswerView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.videolesson.policy.LessonAnswerRules;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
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
  private static final int SCORE_HARD = 0;
  private static final int SCORE_OK = 60;
  private static final int SCORE_GOOD = 100;

  private final LessonWork work;
  private final VideoLearners learners;
  private final PracticeAnswerLog answerLog;
  private final ValidationPipeline<RecordPracticeAnswerCommand> validationPipeline;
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
    final RecordPracticeAnswerCommand answer = toPracticeAnswer(command, sentence);
    validationPipeline.validate(ctx, answer);
    final Long transcriptId =
        answer.transcriptId() == null ? null : Long.valueOf(answer.transcriptId());
    final Optional<PracticeAnswerLog.Logged> logged =
        answerLog.append(learner, answer, transcriptId, command.clientAnswerId(), now);
    if (logged.isEmpty()) {
      return new LessonAnswerView(
          work.progressOf(sentence.assignment(), sentence.progress().studentId()), false);
    }

    return new LessonAnswerView(
        work.record(
            sentence,
            before ->
                shadowing
                    ? before.shadowed(command.selfRating(), now)
                    : before.dictated(command.score(), now),
            now),
        logged.get().cardCreated());
  }

  /** The exercise as self-study would report it, with the sentence taken from the lesson. */
  private static RecordPracticeAnswerCommand toPracticeAnswer(
      final AnswerLessonSentenceCommand command, final LessonWork.Sentence sentence) {
    final LessonContent content = sentence.content();
    final LessonCue cue = content.cues().get(sentence.cueIndex());
    final boolean shadowing = command.kind() == PracticeExerciseKind.SHADOWING;
    final SelfRating rating = command.selfRating();

    return new RecordPracticeAnswerCommand(
        content.videoId(),
        content.transcriptId(),
        content.language(),
        command.kind(),
        cue.startMs(),
        cue.endMs(),
        cue.text(),
        List.of(shadowing ? rating.name().toLowerCase(Locale.ROOT) : command.typed()),
        shadowing ? Integer.valueOf(rating == SelfRating.HARD ? 0 : 1) : command.correctCount(),
        shadowing ? Integer.valueOf(1) : command.totalCount(),
        shadowing ? Integer.valueOf(scoreOf(rating)) : command.score(),
        rating,
        PracticeContext.LESSON,
        content.title(),
        cue.translation());
  }

  private static int scoreOf(final SelfRating rating) {
    return switch (rating) {
      case HARD -> SCORE_HARD;
      case OK -> SCORE_OK;
      case GOOD -> SCORE_GOOD;
    };
  }
}
