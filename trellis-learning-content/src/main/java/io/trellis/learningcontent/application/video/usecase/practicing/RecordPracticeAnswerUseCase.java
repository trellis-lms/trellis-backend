package io.trellis.learningcontent.application.video.usecase.practicing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.video.mapper.PracticeAnswerMapper;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PracticeAnswerLog;
import io.trellis.learningcontent.application.video.support.PracticeAttempt;
import io.trellis.learningcontent.application.video.support.PracticeSentence;
import io.trellis.learningcontent.application.video.support.PracticeSentences;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.policy.PracticeBlankRules;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grades one answered practice exercise against the sentence the server holds and records it, the
 * raw material for the learner's progress, review and lessons later. The learner is the signed-in
 * user's {@link VideoLearner}; the study date is the answer's {@link StudyDay} in that learner's
 * time zone, which is all the streak needs: it is read from the answers, never counted here. An
 * {@code Idempotency-Key} makes a resend (the browser re-sends on page leave) return the first
 * result instead of a second row. A miss, or two shaky answers of a sentence in a row, also makes
 * that sentence's review card when the learner lets practice do so.
 */
@Service
@RequiredArgsConstructor
public class RecordPracticeAnswerUseCase {
  private final PracticeAnswerLog answerLog;
  private final VideoLearners learners;
  private final PracticeSentences sentences;
  private final ValidationPipeline<RecordPracticeAnswerCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "video.practice.answer.record")
  public PracticeAnswerView execute(
      final RequestContext ctx,
      final RecordPracticeAnswerCommand command,
      final String idempotencyKey) {
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final PracticeSentence sentence = sentenceOf(learner, command);
    if (command.kind() == PracticeExerciseKind.FILL_BLANK) {
      final Violations violations = new Violations();
      PracticeBlankRules.check(
          sentence.text(),
          command.blanks(),
          VideoValidationCodes.INVALID,
          VideoValidationCodes.TOO_MANY,
          violations);
      violations.throwIfAny();
    }
    final PracticeAttempt attempt =
        new PracticeAttempt(
            sentence,
            command.kind(),
            command.typed(),
            command.blanks(),
            command.selfRating(),
            command.context(),
            command.videoTitle(),
            command.translation());
    // Without a client answer id the append cannot be refused.
    final PracticeAnswerLog.Logged logged =
        answerLog.append(learner, attempt, null, DatabaseInstants.now(clock)).orElseThrow();

    final SentenceCards.Saved card = logged.card();
    return PracticeAnswerMapper.toPracticeAnswerView(
        logged.answer(),
        logged.grade(),
        card == null ? null : card.card(),
        card != null && card.created());
  }

  /**
   * A review card names its own sentence; a transcript line is found by its exact times. A typed
   * kind on any other line cannot be graded, so it is refused; a self-rated one keeps the browser's
   * text.
   */
  private PracticeSentence sentenceOf(
      final VideoLearner learner, final RecordPracticeAnswerCommand command) {
    if (command.reviewCardId() != null) {
      return sentences.ofCard(learner.id(), command.reviewCardId());
    }
    if (command.transcriptId() != null) {
      return sentences.ofLine(
          command.videoId(),
          command.transcriptId(),
          command.segmentStartMs(),
          command.segmentEndMs());
    }
    if (!command.kind().isSelfRated()) {
      throw VideoErrors.practiceSentenceUnknown("line of video " + command.videoId());
    }
    return PracticeSentence.ofBrowser(
        command.videoId(),
        command.language(),
        command.segmentStartMs(),
        command.segmentEndMs(),
        command.sentence());
  }
}
